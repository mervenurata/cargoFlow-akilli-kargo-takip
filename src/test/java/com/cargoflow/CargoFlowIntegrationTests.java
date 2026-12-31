package com.cargoflow;

import com.cargoflow.dto.*;
import com.cargoflow.exception.BusinessException;
import com.cargoflow.exception.UnauthorizedAccessException;
import com.cargoflow.model.Gonderi;
import com.cargoflow.model.Kullanici;
import com.cargoflow.repository.*;
import com.cargoflow.security.CargoFlowUserDetails;
import com.cargoflow.service.*;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Gerçek PostgreSQL 16 üzerinde 40 senaryoluk uçtan uca entegrasyon test paketi.
 * H2 yerine doğrudan PostgreSQL PL/pgSQL fonksiyon, procedure, trigger, view ve transaction davranışını doğrular.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class CargoFlowIntegrationTests {

    @Autowired private Flyway flyway;
    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private AuthService authService;
    @Autowired private ShipmentService shipmentService;
    @Autowired private LockerService lockerService;
    @Autowired private ReportService reportService;
    @Autowired private UserRepository userRepository;
    @Autowired private ShipmentRepository shipmentRepository;

    private CargoFlowUserDetails musteri1;
    private CargoFlowUserDetails musteri2;
    private CargoFlowUserDetails kurye1;
    private CargoFlowUserDetails admin1;

    private final String runTag = String.valueOf(System.currentTimeMillis() % 100000);

    @BeforeAll
    void initTestUsers() {
        musteri1 = new CargoFlowUserDetails(userRepository.findByEmail("musteri@cargoflow.com").orElseThrow());
        musteri2 = new CargoFlowUserDetails(userRepository.findByEmail("zeynep@cargoflow.com").orElseThrow());
        kurye1 = new CargoFlowUserDetails(userRepository.findByEmail("kurye@cargoflow.com").orElseThrow());
        admin1 = new CargoFlowUserDetails(userRepository.findByEmail("admin@cargoflow.com").orElseThrow());
    }

    private ShipmentCreateRequest validAddressShipment() {
        ShipmentCreateRequest req = new ShipmentCreateRequest();
        req.setAliciAd("Mehmet Aydın");
        req.setAliciTelefon("532-555-4433");
        req.setAliciEmail("mehmet.aydin@example.com");
        req.setCikisSubeId(2L);
        req.setVarisSubeId(1L);
        req.setEnCm(BigDecimal.valueOf(30));
        req.setBoyCm(BigDecimal.valueOf(40));
        req.setYukseklikCm(BigDecimal.valueOf(20));
        req.setGercekAgirlikKg(BigDecimal.valueOf(2.5));
        req.setIcerikAciklama("Kitap ve kırtasiye paketi");
        req.setOncelik("STANDART");
        req.setTeslimTipi("ADRES");
        req.setAliciAdresId(1L);
        return req;
    }

    // 1. Başarılı kullanıcı kaydı
    @Test @Order(1)
    void t01_successfulRegistration() {
        String email = "kaan.test." + runTag + "@example.com";
        RegisterRequest req = new RegisterRequest();
        req.setAd("Kaan");
        req.setSoyad("Testci");
        req.setEmail(email);
        req.setTelefon("0532 111 22 33");
        req.setSifre("GucluSifre123");
        req.setSifreTekrar("GucluSifre123");

        Long id = authService.registerCustomer(req);
        assertNotNull(id);
        Kullanici saved = userRepository.findByEmail(email).orElseThrow();
        assertEquals("532-111-2233", saved.getTelefon());
        assertTrue(saved.getSifreHash().startsWith("$2"));
    }

    // 2. Tekrarlanan e-posta ile kayıt engeli
    @Test @Order(2)
    void t02_duplicateEmailRegistrationBlocked() {
        RegisterRequest req = new RegisterRequest();
        req.setAd("Ahmet");
        req.setSoyad("Tekrar");
        req.setEmail("musteri@cargoflow.com");
        req.setTelefon("532-222-3344");
        req.setSifre("GucluSifre123");
        req.setSifreTekrar("GucluSifre123");

        assertThrows(BusinessException.class, () -> authService.registerCustomer(req));
    }

    // 3. Başarılı giriş
    @Test @Order(3)
    void t03_successfulLogin() throws Exception {
        mockMvc.perform(post("/giris").with(csrf())
                        .param("email", "musteri@cargoflow.com")
                        .param("sifre", "Musteri123!"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/musteri/panel"));
    }

    // 4. Yanlış şifre ile giriş reddi
    @Test @Order(4)
    void t04_wrongPasswordLoginRejected() throws Exception {
        mockMvc.perform(post("/giris").with(csrf())
                        .param("email", "musteri@cargoflow.com")
                        .param("sifre", "YanlisSifre999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/giris?hata=true"));
    }

    // 5. Yetkisiz admin sayfası erişimi engeli
    @Test @Order(5)
    @WithUserDetails("musteri@cargoflow.com")
    void t05_unauthorizedAdminPageAccessBlocked() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isForbidden());
    }

    // 6, 11, 12. Başarılı gönderi oluşturma + Fatura oluşturma + Otomatik kurye atama
    @Test @Order(6)
    void t06_t11_t12_createShipmentInvoiceAndAutoAssignCourier() {
        ShipmentCreateResult res = shipmentService.createShipment(musteri1, validAddressShipment());
        assertNotNull(res.gonderiId());
        assertTrue(res.takipNo().startsWith("CF-"));
        assertTrue(res.toplamTutar().compareTo(BigDecimal.ZERO) > 0);
        assertNotNull(res.atananKuryeId());
        assertNotNull(shipmentService.getInvoiceAuthorized(res.gonderiId(), musteri1));
    }

    // 7. Negatif paket boyutu reddi
    @Test @Order(7)
    void t07_negativeDimensionBlocked() {
        assertThrows(BusinessException.class, () ->
                shipmentService.previewPrice(musteri1.getKullaniciId(), 1L, 2L,
                        BigDecimal.valueOf(-10), BigDecimal.valueOf(30), BigDecimal.valueOf(20),
                        BigDecimal.valueOf(2), "STANDART", null));
    }

    // 8. Desi hesaplama doğruluğu (50x40x30 / 3000 = 20.00)
    @Test @Order(8)
    void t08_desiCalculationAccuracy() {
        PricePreviewResponse p = shipmentService.previewPrice(
                musteri1.getKullaniciId(), 1L, 2L,
                BigDecimal.valueOf(50), BigDecimal.valueOf(40), BigDecimal.valueOf(30),
                BigDecimal.valueOf(1.0), "STANDART", null);
        assertEquals(0, p.desi().compareTo(BigDecimal.valueOf(20.00)));
        assertEquals(0, p.bazAgirlik().compareTo(BigDecimal.valueOf(20.00)));
        assertEquals("DESI", p.kullanilanAgirlikTipi());
    }

    // 9. Gerçek ağırlığın desiden büyük olması
    @Test @Order(9)
    void t09_realWeightGreaterThanDesi() {
        PricePreviewResponse p = shipmentService.previewPrice(
                musteri1.getKullaniciId(), 1L, 2L,
                BigDecimal.valueOf(20), BigDecimal.valueOf(20), BigDecimal.valueOf(15),
                BigDecimal.valueOf(14.5), "STANDART", null);
        assertEquals(0, p.bazAgirlik().compareTo(BigDecimal.valueOf(14.50)));
        assertEquals("GERCEK", p.kullanilanAgirlikTipi());
    }

    // 10. Mesafeye göre ücret farklılaşması
    @Test @Order(10)
    void t10_distanceBasedPricing() {
        // İstanbul-Bursa (155 km) vs İstanbul-Antalya (700 km)
        PricePreviewResponse yakin = shipmentService.previewPrice(
                musteri1.getKullaniciId(), 2L, 4L,
                BigDecimal.valueOf(30), BigDecimal.valueOf(30), BigDecimal.valueOf(20),
                BigDecimal.valueOf(2), "STANDART", null);
        PricePreviewResponse uzak = shipmentService.previewPrice(
                musteri1.getKullaniciId(), 2L, 5L,
                BigDecimal.valueOf(30), BigDecimal.valueOf(30), BigDecimal.valueOf(20),
                BigDecimal.valueOf(2), "STANDART", null);
        assertTrue(uzak.toplamTutar().compareTo(yakin.toplamTutar()) > 0);
    }

    // 13 & 14. Kurye kapasite aşımı ve aynı anda 2 eş zamanlı kurye atama yarış durumu kontrolü
    @Test @Order(11)
    void t13_t14_courierCapacityOverflowAndConcurrency() throws Exception {
        // Yeni 1 kapasiteli test kuryesi oluştur (Şube 5, Bölge 7)
        Long userId = userRepository.insertUser("Yaris", "Kurye", "yaris.kurye." + runTag + "@cargoflow.com",
                "$2a$10$abcdefabcdefabcdefabcdeuW9kS5M1S5M1S5M1S5M1S5M1S5M1S5", "533-911-2233", "KURYE");
        Long testKuryeId = jdbc.queryForObject(
                "INSERT INTO kurye (kullanici_id, sube_id, bolge_id, gunluk_kapasite, mevcut_yuk, aktif) VALUES (?, 5, 7, 1, 0, TRUE) RETURNING kurye_id",
                Long.class, userId);

        ShipmentCreateResult g1 = shipmentService.createShipment(musteri1, validAddressShipment());
        ShipmentCreateResult g2 = shipmentService.createShipment(musteri1, validAddressShipment());

        // İki iş parçacığı aynı anda kapasitesi 1 olan testKuryeId'ye manuel atama denesin
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch startGate = new CountDownLatch(1);
        Callable<Boolean> task1 = () -> {
            startGate.await();
            try { shipmentService.assignCourier(g1.gonderiId(), testKuryeId, admin1); return true; }
            catch (BusinessException ex) { return false; }
        };
        Callable<Boolean> task2 = () -> {
            startGate.await();
            try { shipmentService.assignCourier(g2.gonderiId(), testKuryeId, admin1); return true; }
            catch (BusinessException ex) { return false; }
        };

        Future<Boolean> f1 = pool.submit(task1);
        Future<Boolean> f2 = pool.submit(task2);
        startGate.countDown();
        boolean r1 = f1.get(10, TimeUnit.SECONDS);
        boolean r2 = f2.get(10, TimeUnit.SECONDS);
        pool.shutdown();

        // Tam olarak biri başarılı, diğeri kapasite aşımından reddedilmiş olmalı!
        assertTrue(r1 ^ r2, "Eş zamanlı atamada yalnızca bir işlem kapasiteyi alabilmeli!");
        Integer finalLoad = jdbc.queryForObject("SELECT mevcut_yuk FROM kurye WHERE kurye_id = ?", Integer.class, testKuryeId);
        assertEquals(1, finalLoad);
    }

    // 15, 16, 17. Geçerli durum geçişi, geçersiz durum geçişi ve teslim sonrası değişiklik engeli
    @Test @Order(12)
    void t15_t16_t17_statusTransitionsAndTerminalLock() {
        ShipmentCreateResult res = shipmentService.createShipment(musteri1, validAddressShipment());

        // Geçersiz atlama: HAZIRLANDI -> TESLIM_EDILDI
        assertThrows(BusinessException.class, () ->
                shipmentService.updateStatus(res.gonderiId(), "TESLIM_EDILDI", "Hatalı atlama", admin1));

        // Geçerli akış
        shipmentService.updateStatus(res.gonderiId(), "SUBEDE", "Şube kabul", admin1);
        shipmentService.updateStatus(res.gonderiId(), "YOLDA", "Transfer", admin1);
        shipmentService.updateStatus(res.gonderiId(), "DAGITIMDA", "Dağıtım", admin1);
        shipmentService.updateStatus(res.gonderiId(), "TESLIM_EDILDI", "Teslim edildi", admin1);

        // Teslim sonrası değişiklik engeli
        assertThrows(BusinessException.class, () ->
                shipmentService.updateStatus(res.gonderiId(), "YOLDA", "Geri alma", admin1));
    }

    // 18 & 19. Başarılı gönderi iptali (HAZIRLANDI) ve geçersiz iptal (YOLDA)
    @Test @Order(13)
    void t18_t19_validAndInvalidCancellation() {
        ShipmentCreateResult r1 = shipmentService.createShipment(musteri1, validAddressShipment());
        shipmentService.cancelByCustomer(r1.gonderiId(), musteri1, "Vazgeçtim");
        assertEquals("IPTAL", shipmentService.getShipmentAuthorized(r1.gonderiId(), musteri1).getDurum());

        ShipmentCreateResult r2 = shipmentService.createShipment(musteri1, validAddressShipment());
        shipmentService.updateStatus(r2.gonderiId(), "SUBEDE", "Şubede", admin1);
        shipmentService.updateStatus(r2.gonderiId(), "YOLDA", "Yolda", admin1);
        assertThrows(BusinessException.class, () ->
                shipmentService.cancelByCustomer(r2.gonderiId(), musteri1, "Yolda iptal denemesi"));
    }

    // 20, 21, 22, 23. Zamanında teslim, gecikmeli teslim + otomatik %15 kupon + kuponun tekrar kullanım engeli
    @Test @Order(14)
    void t20_t21_t22_t23_slaOnTimeDelayedAutoCouponAndNoReuse() {
        // Zamanında teslim
        ShipmentCreateResult onTime = shipmentService.createShipment(musteri1, validAddressShipment());
        shipmentService.updateStatus(onTime.gonderiId(), "SUBEDE", "Şube", admin1);
        shipmentService.updateStatus(onTime.gonderiId(), "YOLDA", "Yolda", admin1);
        shipmentService.updateStatus(onTime.gonderiId(), "DAGITIMDA", "Dağıtım", admin1);
        shipmentService.updateStatus(onTime.gonderiId(), "TESLIM_EDILDI", "Zamanında", admin1);
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM gecikme_log WHERE gonderi_id = ?", Integer.class, onTime.gonderiId()));

        // Gecikmeli teslim -> otomatik gecikme_log + %15 kupon
        ShipmentCreateResult delayed = shipmentService.createShipment(musteri1, validAddressShipment());
        jdbc.update("UPDATE gonderi SET tahmini_teslim_tarihi = CURRENT_TIMESTAMP - INTERVAL '8 hours' WHERE gonderi_id = ?", delayed.gonderiId());
        shipmentService.updateStatus(delayed.gonderiId(), "SUBEDE", "Şube", admin1);
        shipmentService.updateStatus(delayed.gonderiId(), "YOLDA", "Yolda", admin1);
        shipmentService.updateStatus(delayed.gonderiId(), "DAGITIMDA", "Dağıtım", admin1);
        shipmentService.updateStatus(delayed.gonderiId(), "TESLIM_EDILDI", "Gecikmeli", admin1);

        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM gecikme_log WHERE gonderi_id = ?", Integer.class, delayed.gonderiId()));
        String autoCode = jdbc.queryForObject("SELECT kod FROM kupon WHERE kaynak_gonderi_id = ?", String.class, delayed.gonderiId());
        assertNotNull(autoCode);

        // Kuponu bir kez kullan
        ShipmentCreateRequest reqWithCoupon = validAddressShipment();
        reqWithCoupon.setKuponKodu(autoCode);
        ShipmentCreateResult discounted = shipmentService.createShipment(musteri1, reqWithCoupon);
        assertNotNull(discounted.gonderiId());

        // Aynı kuponu tekrar kullanma engeli
        ShipmentCreateRequest reqReuse = validAddressShipment();
        reqReuse.setKuponKodu(autoCode);
        assertThrows(BusinessException.class, () -> shipmentService.createShipment(musteri1, reqReuse));
    }

    // 24, 25, 26, 27, 28, 29, 30, 40. Akıllı kargo dolabı tam senaryosu (rezervasyon, dolu dolap, PIN, süre, iade)
    @Test @Order(15)
    void t24_to_t30_and_t40_smartLockerFullLifecycle() {
        Integer bosOnce = jdbc.queryForObject(
                "SELECT bos_goz FROM dolap_goz_kapasite WHERE dolap_id = 1 AND goz_boyutu = 'KUCUK'", Integer.class);

        ShipmentCreateRequest req = validAddressShipment();
        req.setEnCm(BigDecimal.valueOf(20));
        req.setBoyCm(BigDecimal.valueOf(20));
        req.setYukseklikCm(BigDecimal.valueOf(15));
        req.setGercekAgirlikKg(BigDecimal.valueOf(1.2));
        req.setTeslimTipi("DOLAP");
        req.setAliciAdresId(null);
        req.setDolapId(1L);

        // 24. Başarılı dolap rezervasyonu
        ShipmentCreateResult created = shipmentService.createShipment(musteri1, req);
        assertNotNull(created.dolapPin());
        assertEquals(6, created.dolapPin().length());
        assertEquals(bosOnce - 1, jdbc.queryForObject(
                "SELECT bos_goz FROM dolap_goz_kapasite WHERE dolap_id = 1 AND goz_boyutu = 'KUCUK'", Integer.class));

        // 25. Dolu dolaba rezervasyon engeli
        jdbc.update("UPDATE dolap_goz_kapasite SET bos_goz = 0 WHERE dolap_id = 2 AND goz_boyutu = 'KUCUK'");
        ShipmentCreateRequest fullReq = validAddressShipment();
        fullReq.setEnCm(BigDecimal.valueOf(20)); fullReq.setBoyCm(BigDecimal.valueOf(20)); fullReq.setYukseklikCm(BigDecimal.valueOf(15));
        fullReq.setTeslimTipi("DOLAP"); fullReq.setAliciAdresId(null); fullReq.setDolapId(2L);
        assertThrows(BusinessException.class, () -> shipmentService.createShipment(musteri1, fullReq));
        jdbc.update("UPDATE dolap_goz_kapasite SET bos_goz = toplam_goz WHERE dolap_id = 2 AND goz_boyutu = 'KUCUK'");

        // Dağıtıma çıkar ve dolaba yerleştir
        shipmentService.updateStatus(created.gonderiId(), "SUBEDE", "Şube", admin1);
        shipmentService.updateStatus(created.gonderiId(), "YOLDA", "Yolda", admin1);
        shipmentService.updateStatus(created.gonderiId(), "DAGITIMDA", "Dağıtım", admin1);
        lockerService.placeParcelInLocker(created.gonderiId(), admin1);

        // 27. Yanlış PIN ile teslimat engeli + deneme sayacı artışı
        assertThrows(BusinessException.class, () -> lockerService.collectWithPin(created.gonderiId(), "000000", musteri1));
        Integer attempts = jdbc.queryForObject("SELECT hatali_deneme_sayisi FROM dolap_teslim WHERE gonderi_id = ?", Integer.class, created.gonderiId());
        assertEquals(1, attempts);

        // 28. Süresi dolmuş PIN engeli
        jdbc.update("UPDATE dolap_teslim SET pin_son_kullanma = CURRENT_TIMESTAMP - INTERVAL '1 hour' WHERE gonderi_id = ?", created.gonderiId());
        assertThrows(BusinessException.class, () -> lockerService.collectWithPin(created.gonderiId(), created.dolapPin(), musteri1));

        // Süreyi geri aç (veya yeni PIN üret) -> 26 & 30. Doğru PIN ile teslimat ve kapasitenin geri kazanılması
        String freshPin = lockerService.regeneratePin(created.gonderiId(), musteri1);
        lockerService.collectWithPin(created.gonderiId(), freshPin, musteri1);
        assertEquals("TESLIM_EDILDI", shipmentService.getShipmentAuthorized(created.gonderiId(), musteri1).getDurum());
        assertEquals(bosOnce, jdbc.queryForObject(
                "SELECT bos_goz FROM dolap_goz_kapasite WHERE dolap_id = 1 AND goz_boyutu = 'KUCUK'", Integer.class));

        // 29. Kullanılmış PIN tekrar kullanım engeli
        assertThrows(BusinessException.class, () -> lockerService.collectWithPin(created.gonderiId(), freshPin, musteri1));

        // 40. Dolap rezervasyonu iptalinde kapasite iadesi
        ShipmentCreateResult toCancel = shipmentService.createShipment(musteri1, req);
        assertEquals(bosOnce - 1, jdbc.queryForObject(
                "SELECT bos_goz FROM dolap_goz_kapasite WHERE dolap_id = 1 AND goz_boyutu = 'KUCUK'", Integer.class));
        shipmentService.cancelByCustomer(toCancel.gonderiId(), musteri1, "Dolap iptal testi");
        assertEquals(bosOnce, jdbc.queryForObject(
                "SELECT bos_goz FROM dolap_goz_kapasite WHERE dolap_id = 1 AND goz_boyutu = 'KUCUK'", Integer.class));
    }

    // 31, 32, 33, 34. Hasar bildirimi + teslim edilmemiş değerlendirme engeli + audit log
    @Test @Order(16)
    void t31_t32_t33_t34_damageStatusEvaluationGuardAndAuditLog() {
        Integer logBefore = jdbc.queryForObject("SELECT COUNT(*) FROM islem_log", Integer.class);
        ShipmentCreateRequest req = validAddressShipment();

        ShipmentCreateResult res = shipmentService.createShipment(musteri1, req);
        // 33. Teslim edilmemiş gönderiye değerlendirme engeli
        EvaluationRequest eval = new EvaluationRequest();
        eval.setPuan(5);
        assertThrows(BusinessException.class, () -> shipmentService.submitEvaluation(res.gonderiId(), eval, musteri1));

        // 31 & 32. HASARLI durum geçişi
        shipmentService.updateStatus(res.gonderiId(), "SUBEDE", "Şube", admin1);
        shipmentService.updateStatus(res.gonderiId(), "YOLDA", "Yolda", admin1);
        shipmentService.updateStatus(res.gonderiId(), "HASARLI", "Transferde hasarlandı", admin1);
        assertEquals("HASARLI", shipmentService.getShipmentAuthorized(res.gonderiId(), admin1).getDurum());

        // 34. Audit log oluştu
        Integer logAfter = jdbc.queryForObject("SELECT COUNT(*) FROM islem_log", Integer.class);
        assertTrue(logAfter > logBefore);
    }

    // 35. Transaction rollback: geçersiz kuponla gönderi denemesi yarım kayıt bırakmaz
    @Test @Order(17)
    void t35_transactionRollbackNoPartialRecords() {
        Integer gBefore = jdbc.queryForObject("SELECT COUNT(*) FROM gonderi", Integer.class);
        Integer fBefore = jdbc.queryForObject("SELECT COUNT(*) FROM fatura", Integer.class);

        ShipmentCreateRequest badReq = validAddressShipment();
        badReq.setKuponKodu("OLMAYAN-KUPON-999");
        assertThrows(BusinessException.class, () -> shipmentService.createShipment(musteri1, badReq));

        assertEquals(gBefore, jdbc.queryForObject("SELECT COUNT(*) FROM gonderi", Integer.class));
        assertEquals(fBefore, jdbc.queryForObject("SELECT COUNT(*) FROM fatura", Integer.class));
    }

    @Test
    void arayuzSemasi() {
        assertEquals(0, jdbc.queryForObject("""
            SELECT count(*) FROM information_schema.columns WHERE table_schema = current_schema()
            AND ((table_name='gecikme_log' AND column_name IN ('kurye_id','sube_id','gecikme_saat','kayit_zamani'))
              OR (table_name='islem_log' AND column_name IN ('kayit_id','eski_deger','yeni_deger'))
              OR (table_name='dolap_teslim' AND column_name='teslim_alma_zamani')
              OR (table_name='gonderi_hareket' AND column_name='eski_durum'))
            """, Integer.class));
        assertTrue(jdbc.queryForObject("""
            SELECT to_regclass('v_geciken_gonderiler') IS NULL AND to_regclass('v_gonderi_takip') IS NULL
              AND to_regprocedure('sp_kurye_performans(bigint)') IS NULL
            """, Boolean.class));
    }

    // 36. Rapor sorgularının doğruluğu
    @Test @Order(18)
    void t36_allReportsReturnRealData() {
        assertFalse(reportService.getBranchRevenueReport(null, null, null, null).isEmpty());
        assertFalse(reportService.getCourierPerformanceReport(null, null).isEmpty());
        assertFalse(reportService.getCustomerHistoryReport(null).isEmpty());
        assertFalse(reportService.getMonthlyTrendReport(null, null, null).isEmpty());
        assertFalse(reportService.getBusiestBranchesReport().isEmpty());
        assertFalse(reportService.getTopCustomersReport().isEmpty());
        assertFalse(reportService.getInvoiceDesiReport(null, null, null).isEmpty());
        assertFalse(reportService.getLockerOccupancyReport().isEmpty());
    }

    // 37. Başka müşterinin gönderisine yetkisiz erişim engeli
    @Test @Order(19)
    void t37_crossCustomerUnauthorizedAccessBlocked() {
        ShipmentCreateResult m1Shipment = shipmentService.createShipment(musteri1, validAddressShipment());
        assertThrows(UnauthorizedAccessException.class, () ->
                shipmentService.getShipmentAuthorized(m1Shipment.gonderiId(), musteri2));
    }

    // 38 & 39. Kalıcılık doğrulaması ve kurye değiştirme işleminde kapasite tutarlılığı
    @Test @Order(20)
    void t38_t39_persistenceAndCourierReassignmentLoadSync() {
        ShipmentCreateResult res = shipmentService.createShipment(musteri1, validAddressShipment());
        Long oldCourier = res.atananKuryeId();
        Long newCourier = jdbc.queryForObject(
                "SELECT kurye_id FROM kurye WHERE kurye_id <> ? AND aktif = TRUE AND mevcut_yuk < gunluk_kapasite ORDER BY mevcut_yuk ASC LIMIT 1",
                Long.class, oldCourier);

        Integer oldLoadBefore = jdbc.queryForObject("SELECT mevcut_yuk FROM kurye WHERE kurye_id = ?", Integer.class, oldCourier);
        Integer newLoadBefore = jdbc.queryForObject("SELECT mevcut_yuk FROM kurye WHERE kurye_id = ?", Integer.class, newCourier);

        shipmentService.assignCourier(res.gonderiId(), newCourier, admin1);

        Integer oldLoadAfter = jdbc.queryForObject("SELECT mevcut_yuk FROM kurye WHERE kurye_id = ?", Integer.class, oldCourier);
        Integer newLoadAfter = jdbc.queryForObject("SELECT mevcut_yuk FROM kurye WHERE kurye_id = ?", Integer.class, newCourier);

        assertEquals(oldLoadBefore - 1, oldLoadAfter);
        assertEquals(newLoadBefore + 1, newLoadAfter);

        // Yeni bağlantıda kalıcılık kontrolü
        Gonderi persisted = shipmentRepository.findById(res.gonderiId()).orElseThrow();
        assertEquals(newCourier, persisted.getKuryeId());
    }
}
