package com.cargoflow;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Tüm Thymeleaf ekranlarının, rol tabanlı erişim kurallarının, JSON API uç noktalarının
 * ve ticari marka/gizlilik kurallarının uçtan uca doğrulama testleri.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WebUiVerificationTests {

    @Autowired
    private MockMvc mockMvc;

    private static final List<String> FORBIDDEN_UI_STRINGS = List.of(
            "gazi üniversitesi", "dönem projesi", "öğrenci projesi", "ödev", "öğretim üyesi",
            "sp_gonderi_olustur", "trg_durum_gecis_kontrol", "trg_kurye_kapasite",
            "select * from", "foreign key constraint", "stack trace"
    );

    private void assertCleanCommercialHtml(String url, MvcResult result) throws Exception {
        String html = result.getResponse().getContentAsString().toLowerCase();
        assertTrue(html.contains("cargoflow"), url + " sayfasında CargoFlow marka kimliği görünmeli");
        for (String forbidden : FORBIDDEN_UI_STRINGS) {
            assertFalse(html.contains(forbidden),
                    url + " sayfasında yasaklı teknik veya akademik ifade tespit edildi: " + forbidden);
        }
    }

    @Test
    void publicPagesRenderCleanly() throws Exception {
        for (String url : List.of("/giris", "/kayit", "/takip", "/takip/CF-DEMO-YLD001")) {
            MvcResult res = mockMvc.perform(get(url))
                    .andExpect(status().isOk())
                    .andReturn();
            assertCleanCommercialHtml(url, res);
        }
    }

    @Test
    @WithUserDetails("musteri@cargoflow.com")
    void customerPagesAndApisRenderCleanly() throws Exception {
        List<String> urls = List.of(
                "/musteri/panel", "/musteri/gonderi-olustur", "/musteri/gonderiler",
                "/musteri/kuponlar", "/musteri/dolaplar", "/musteri/adresler"
        );
        for (String url : urls) {
            MvcResult res = mockMvc.perform(get(url))
                    .andExpect(status().isOk())
                    .andReturn();
            assertCleanCommercialHtml(url, res);
        }

        // Canlı fiyat önizleme API (50x40x30 cm, 1 kg -> 20 desi)
        mockMvc.perform(get("/api/fiyat-onizle")
                        .param("cikisSubeId", "1")
                        .param("varisSubeId", "2")
                        .param("enCm", "50")
                        .param("boyCm", "40")
                        .param("yukseklikCm", "30")
                        .param("agirlikKg", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.basarili").value(true))
                .andExpect(jsonPath("$.veri.desi").value(20.0));

        // Varış şubesine göre akıllı filtreleme API (Ankara şubesi -> yalnızca Ankara dolapları)
        MvcResult filterRes = mockMvc.perform(get("/api/varis-secenekleri")
                        .param("varisSubeId", "1")
                        .param("enCm", "25")
                        .param("boyCm", "30")
                        .param("yukseklikCm", "15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.varisIl").value("Ankara"))
                .andReturn();
        String json = filterRes.getResponse().getContentAsString();
        assertTrue(json.contains("Ankara"));
        assertFalse(json.contains("İstanbul Kadıköy Rıhtım"));

        // Kullanılabilir kuponlar API
        mockMvc.perform(get("/api/kuponlarim"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.basarili").value(true));

        // Müşteri kurye veya admin paneline erişemez
        mockMvc.perform(get("/kurye/panel")).andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("kurye@cargoflow.com")
    void courierPagesRenderCleanly() throws Exception {
        for (String url : List.of("/kurye/panel", "/kurye/gecmis", "/kurye/degerlendirmeler")) {
            MvcResult res = mockMvc.perform(get(url))
                    .andExpect(status().isOk())
                    .andReturn();
            assertCleanCommercialHtml(url, res);
        }
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/musteri/panel")).andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("admin@cargoflow.com")
    void adminPagesAndReportsRenderCleanly() throws Exception {
        List<String> urls = List.of(
                "/admin/dashboard", "/admin/gonderiler", "/admin/subeler", "/admin/kuryeler",
                "/admin/araclar", "/admin/bolgeler", "/admin/mesafeler", "/admin/tarifeler",
                "/admin/dolaplar", "/admin/kullanicilar", "/admin/islemler",
                "/admin/raporlar?sekme=sube-gelir",
                "/admin/raporlar?sekme=kurye-performans",
                "/admin/raporlar?sekme=musteri-gecmis",
                "/admin/raporlar?sekme=aylik-trend",
                "/admin/raporlar?sekme=yogunluk",
                "/admin/raporlar?sekme=fatura-desi",
                "/admin/raporlar?sekme=dolap-doluluk"
        );
        for (String url : urls) {
            MvcResult res = mockMvc.perform(get(url))
                    .andExpect(status().isOk())
                    .andReturn();
            assertCleanCommercialHtml(url, res);
        }

        // Kaldırılan yönetici ekranları artık erişilebilir olmamalı
        mockMvc.perform(get("/admin/gecikmeler")).andExpect(status().isNotFound());
        mockMvc.perform(get("/admin/tazminatlar")).andExpect(status().isNotFound());

        // Yönetici panelinde gecikme, sigorta/tazminat ve kupon öğelerinin kaldırıldığını doğrula
        String dashHtml = mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString().toLowerCase();
        assertFalse(dashHtml.contains("gecikme uyarıları"));
        assertFalse(dashHtml.contains("sigorta &amp; tazminat"));
        assertFalse(dashHtml.contains("geciken gönderiler"));
        assertFalse(dashHtml.contains("aylık gecikme trendi"));

        String reportsHtml = mockMvc.perform(get("/admin/raporlar"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString().toLowerCase();
        assertFalse(reportsHtml.contains("bölge gecikme"));
        assertFalse(reportsHtml.contains("kupon kullanımı"));
        assertFalse(reportsHtml.contains("tazminat raporu"));

        // Dashboard Chart.js JSON API
        mockMvc.perform(get("/api/admin/grafikler"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.aylikTrend").isArray())
                .andExpect(jsonPath("$.durumDagilimi").isArray())
                .andExpect(jsonPath("$.subeGelir").isArray());

        // CSV Dışa Aktarma
        mockMvc.perform(get("/admin/raporlar/export/sube-gelir"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
    }
}
