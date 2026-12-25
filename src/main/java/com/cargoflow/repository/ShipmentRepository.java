package com.cargoflow.repository;

import com.cargoflow.dto.PricePreviewResponse;
import com.cargoflow.dto.ShipmentCreateRequest;
import com.cargoflow.dto.ShipmentCreateResult;
import com.cargoflow.model.*;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.*;

@Repository
public class ShipmentRepository {

    private final JdbcTemplate jdbc;

    public ShipmentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Gonderi> shipmentMapper = (rs, n) -> {
        Gonderi g = new Gonderi();
        g.setGonderiId(rs.getLong("gonderi_id"));
        g.setTakipNo(rs.getString("takip_no"));
        g.setGonderenId(rs.getLong("gonderen_id"));
        g.setGonderenAdSoyad(rs.getString("gonderen_ad_soyad"));
        g.setGonderenTelefon(rs.getString("gonderen_telefon"));
        g.setAliciAd(rs.getString("alici_ad"));
        g.setAliciTelefon(rs.getString("alici_telefon"));
        g.setAliciEmail(rs.getString("alici_email"));
        long aid = rs.getLong("alici_adres_id");
        if (!rs.wasNull()) g.setAliciAdresId(aid);
        g.setAliciTamAdres(rs.getString("alici_tam_adres"));
        g.setCikisSubeId(rs.getLong("cikis_sube_id"));
        g.setCikisSubeAdi(rs.getString("cikis_sube_adi"));
        g.setCikisIl(rs.getString("cikis_il"));
        g.setVarisSubeId(rs.getLong("varis_sube_id"));
        g.setVarisSubeAdi(rs.getString("varis_sube_adi"));
        g.setVarisIl(rs.getString("varis_il"));
        long kid = rs.getLong("kurye_id");
        if (!rs.wasNull()) g.setKuryeId(kid);
        g.setKuryeAdSoyad(rs.getString("kurye_ad_soyad"));
        g.setEnCm(rs.getBigDecimal("en_cm"));
        g.setBoyCm(rs.getBigDecimal("boy_cm"));
        g.setYukseklikCm(rs.getBigDecimal("yukseklik_cm"));
        g.setGercekAgirlikKg(rs.getBigDecimal("gercek_agirlik_kg"));
        g.setDesi(rs.getBigDecimal("desi"));
        g.setIcerikAciklama(rs.getString("icerik_aciklama"));
        g.setTeslimatNotu(rs.getString("teslimat_notu"));
        g.setOncelik(rs.getString("oncelik"));
        g.setUcret(rs.getBigDecimal("ucret"));
        g.setMesafeKm(rs.getBigDecimal("mesafe_km"));
        Timestamp ttt = rs.getTimestamp("tahmini_teslim_tarihi");
        if (ttt != null) g.setTahminiTeslimTarihi(ttt.toLocalDateTime());
        g.setDurum(rs.getString("durum"));
        g.setTeslimTipi(rs.getString("teslim_tipi"));
        long did = rs.getLong("dolap_id");
        if (!rs.wasNull()) g.setDolapId(did);
        g.setDolapAdi(rs.getString("dolap_adi"));
        g.setAtamaAciklama(rs.getString("atama_aciklama"));
        Timestamp ot = rs.getTimestamp("olusturma_tarihi");
        if (ot != null) g.setOlusturmaTarihi(ot.toLocalDateTime());
        Timestamp tt = rs.getTimestamp("teslim_tarihi");
        if (tt != null) g.setTeslimTarihi(tt.toLocalDateTime());
        g.setGecikmisMi(rs.getBoolean("gecikmis_mi"));
        g.setSigortaliMi(rs.getBoolean("sigortali_mi"));
        g.setDegerlendirildiMi(rs.getBoolean("degerlendirildi_mi"));
        return g;
    };

    private static final String BASE_SHIPMENT_SELECT = """
            SELECT g.*,
                   ug.ad || ' ' || ug.soyad AS gonderen_ad_soyad,
                   ug.telefon AS gonderen_telefon,
                   CASE WHEN a.adres_id IS NOT NULL
                        THEN COALESCE(NULLIF(a.mahalle, '') || ', ', '') || a.acik_adres || ' ' || a.posta_kodu || ' ' || ab.ilce || '/' || ab.il
                        ELSE NULL END AS alici_tam_adres,
                   cs.sube_adi AS cikis_sube_adi, cb.il AS cikis_il,
                   vs.sube_adi AS varis_sube_adi, vb.il AS varis_il,
                   COALESCE(uk.ad || ' ' || uk.soyad, 'Atama Bekliyor') AS kurye_ad_soyad,
                   d.dolap_adi,
                   (g.durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE') AND g.tahmini_teslim_tarihi < CURRENT_TIMESTAMP) AS gecikmis_mi,
                   EXISTS (SELECT 1 FROM sigorta sg WHERE sg.gonderi_id = g.gonderi_id) AS sigortali_mi,
                   EXISTS (SELECT 1 FROM degerlendirme dg WHERE dg.gonderi_id = g.gonderi_id) AS degerlendirildi_mi
            FROM gonderi g
            JOIN kullanici ug ON ug.kullanici_id = g.gonderen_id
            JOIN sube cs ON cs.sube_id = g.cikis_sube_id
            JOIN bolge cb ON cb.bolge_id = cs.bolge_id
            JOIN sube vs ON vs.sube_id = g.varis_sube_id
            JOIN bolge vb ON vb.bolge_id = vs.bolge_id
            LEFT JOIN adres a ON a.adres_id = g.alici_adres_id
            LEFT JOIN bolge ab ON ab.bolge_id = a.bolge_id
            LEFT JOIN kurye k ON k.kurye_id = g.kurye_id
            LEFT JOIN kullanici uk ON uk.kullanici_id = k.kullanici_id
            LEFT JOIN dolap d ON d.dolap_id = g.dolap_id
            """;

    public void setAuditActor(String actorEmail) {
        if (actorEmail != null && !actorEmail.isBlank()) {
            jdbc.queryForObject("SELECT set_config('app.current_user', ?, true)", String.class, actorEmail);
        }
    }

    /**
     * Arayüzdeki canlı fiyat önizlemesi için doğrudan PostgreSQL fn_ucret_onizle fonksiyonunu çağırır.
     */
    public PricePreviewResponse callPricePreview(Long kullaniciId, Long cikisSubeId, Long varisSubeId,
                                                 BigDecimal enCm, BigDecimal boyCm, BigDecimal yukseklikCm,
                                                 BigDecimal agirlikKg, String oncelik, boolean sigortaSecildi,
                                                 BigDecimal beyanEdilenDeger, String kuponKodu) {
        return jdbc.queryForObject(
                "SELECT * FROM fn_ucret_onizle(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                (rs, n) -> {
                    Timestamp ts = rs.getTimestamp("tahmini_teslim");
                    return new PricePreviewResponse(
                            rs.getBigDecimal("desi"),
                            rs.getBigDecimal("baz_agirlik"),
                            rs.getString("kullanilan_agirlik_tipi"),
                            rs.getBigDecimal("mesafe_km"),
                            rs.getBigDecimal("ara_tutar"),
                            rs.getBigDecimal("indirim_tutari"),
                            rs.getBigDecimal("sigorta_bedeli"),
                            rs.getBigDecimal("toplam_tutar"),
                            rs.getString("goz_boyutu"),
                            ts != null ? ts.toLocalDateTime() : null,
                            rs.getBoolean("kupon_gecerli"),
                            rs.getString("kupon_mesaj")
                    );
                },
                kullaniciId, cikisSubeId, varisSubeId, enCm, boyCm, yukseklikCm,
                agirlikKg, oncelik, sigortaSecildi,
                beyanEdilenDeger != null ? beyanEdilenDeger : BigDecimal.ZERO,
                kuponKodu
        );
    }

    /**
     * sp_gonderi_olustur stored procedure çağrısı (tamamen atomik).
     */
    public ShipmentCreateResult callCreateShipment(Long gonderenId, ShipmentCreateRequest req, Long aliciAdresId) {
        return jdbc.execute((ConnectionCallback<ShipmentCreateResult>) con -> {
            String call = "CALL sp_gonderi_olustur(?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
            try (CallableStatement cs = con.prepareCall(call)) {
                cs.setLong(1, gonderenId);
                cs.setString(2, req.getAliciAd());
                cs.setString(3, req.getAliciTelefon());
                if (req.getAliciEmail() != null && !req.getAliciEmail().isBlank()) {
                    cs.setString(4, req.getAliciEmail().trim());
                } else {
                    cs.setNull(4, Types.VARCHAR);
                }
                if (aliciAdresId != null) cs.setLong(5, aliciAdresId);
                else cs.setNull(5, Types.BIGINT);

                cs.setLong(6, req.getCikisSubeId());
                cs.setLong(7, req.getVarisSubeId());
                cs.setBigDecimal(8, req.getEnCm());
                cs.setBigDecimal(9, req.getBoyCm());
                cs.setBigDecimal(10, req.getYukseklikCm());
                cs.setBigDecimal(11, req.getGercekAgirlikKg());
                cs.setString(12, req.getIcerikAciklama());
                if (req.getTeslimatNotu() != null && !req.getTeslimatNotu().isBlank()) {
                    cs.setString(13, req.getTeslimatNotu().trim());
                } else {
                    cs.setNull(13, Types.VARCHAR);
                }
                cs.setString(14, req.getOncelik());
                cs.setString(15, req.getTeslimTipi());
                if ("DOLAP".equalsIgnoreCase(req.getTeslimTipi()) && req.getDolapId() != null) {
                    cs.setLong(16, req.getDolapId());
                } else {
                    cs.setNull(16, Types.BIGINT);
                }
                cs.setBoolean(17, req.isSigortaSecildi());
                cs.setBigDecimal(18, req.getBeyanEdilenDeger() != null ? req.getBeyanEdilenDeger() : BigDecimal.ZERO);
                if (req.getKuponKodu() != null && !req.getKuponKodu().isBlank()) {
                    cs.setString(19, req.getKuponKodu().trim());
                } else {
                    cs.setNull(19, Types.VARCHAR);
                }

                cs.registerOutParameter(20, Types.BIGINT);
                cs.registerOutParameter(21, Types.VARCHAR);
                cs.registerOutParameter(22, Types.NUMERIC);
                cs.registerOutParameter(23, Types.VARCHAR);
                cs.registerOutParameter(24, Types.BIGINT);
                cs.execute();

                long kuryeId = cs.getLong(24);
                Long assignedCourier = cs.wasNull() ? null : kuryeId;
                return new ShipmentCreateResult(
                        cs.getLong(20),
                        cs.getString(21),
                        cs.getBigDecimal(22),
                        cs.getString(23),
                        assignedCourier
                );
            }
        });
    }

    /**
     * sp_kurye_ata stored procedure çağrısı (otomatik veya manuel kurye atama).
     */
    public Map<String, Object> callAssignCourier(Long gonderiId, Long manuelKuryeId) {
        return jdbc.execute((ConnectionCallback<Map<String, Object>>) con -> {
            try (CallableStatement cs = con.prepareCall("CALL sp_kurye_ata(?, ?, ?, ?)")) {
                cs.setLong(1, gonderiId);
                if (manuelKuryeId != null) cs.setLong(2, manuelKuryeId);
                else cs.setNull(2, Types.BIGINT);
                cs.registerOutParameter(3, Types.BIGINT);
                cs.registerOutParameter(4, Types.VARCHAR);
                cs.execute();

                Map<String, Object> out = new HashMap<>();
                long kid = cs.getLong(3);
                out.put("kuryeId", cs.wasNull() ? null : kid);
                out.put("aciklama", cs.getString(4));
                return out;
            }
        });
    }

    /**
     * sp_durum_guncelle stored procedure çağrısı.
     */
    public void callUpdateStatus(Long gonderiId, String yeniDurum, Long subeId, String aciklama) {
        jdbc.execute((ConnectionCallback<Void>) con -> {
            try (CallableStatement cs = con.prepareCall("CALL sp_durum_guncelle(?, ?, ?, ?)")) {
                cs.setLong(1, gonderiId);
                cs.setString(2, yeniDurum);
                if (subeId != null) cs.setLong(3, subeId);
                else cs.setNull(3, Types.BIGINT);
                if (aciklama != null && !aciklama.isBlank()) cs.setString(4, aciklama.trim());
                else cs.setNull(4, Types.VARCHAR);
                cs.execute();
                return null;
            }
        });
    }

    /**
     * sp_gonderi_iptal stored procedure çağrısı.
     */
    public void callCancelShipment(Long gonderiId, String neden) {
        jdbc.execute((ConnectionCallback<Void>) con -> {
            try (CallableStatement cs = con.prepareCall("CALL sp_gonderi_iptal(?, ?)")) {
                cs.setLong(1, gonderiId);
                cs.setString(2, neden != null && !neden.isBlank() ? neden.trim() : "Müşteri talebi ile iptal edildi.");
                cs.execute();
                return null;
            }
        });
    }

    public Optional<Gonderi> findById(Long gonderiId) {
        List<Gonderi> list = jdbc.query(BASE_SHIPMENT_SELECT + " WHERE g.gonderi_id = ?", shipmentMapper, gonderiId);
        return list.stream().findFirst();
    }

    public Optional<Gonderi> findByTrackingNumber(String takipNo) {
        List<Gonderi> list = jdbc.query(BASE_SHIPMENT_SELECT + " WHERE UPPER(g.takip_no) = UPPER(?)",
                shipmentMapper, takipNo == null ? "" : takipNo.trim());
        return list.stream().findFirst();
    }

    public List<Gonderi> findByCustomer(Long gonderenId, String durum) {
        if (durum != null && !durum.isBlank()) {
            return jdbc.query(BASE_SHIPMENT_SELECT + " WHERE g.gonderen_id = ? AND g.durum = ? ORDER BY g.olusturma_tarihi DESC",
                    shipmentMapper, gonderenId, durum);
        }
        return jdbc.query(BASE_SHIPMENT_SELECT + " WHERE g.gonderen_id = ? ORDER BY g.olusturma_tarihi DESC",
                shipmentMapper, gonderenId);
    }

    public List<Gonderi> findByCourier(Long kuryeId, boolean onlyActive) {
        if (onlyActive) {
            return jdbc.query(BASE_SHIPMENT_SELECT +
                            " WHERE g.kurye_id = ? AND g.durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE') ORDER BY g.tahmini_teslim_tarihi ASC",
                    shipmentMapper, kuryeId);
        }
        return jdbc.query(BASE_SHIPMENT_SELECT + " WHERE g.kurye_id = ? ORDER BY g.olusturma_tarihi DESC",
                shipmentMapper, kuryeId);
    }

    public List<Gonderi> findAllFiltered(String arama, String durum, Long subeId) {
        StringBuilder sql = new StringBuilder(BASE_SHIPMENT_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (arama != null && !arama.isBlank()) {
            sql.append(" AND (UPPER(g.takip_no) LIKE UPPER(?) OR LOWER(g.alici_ad) LIKE LOWER(?) OR LOWER(ug.ad || ' ' || ug.soyad) LIKE LOWER(?))");
            String pattern = "%" + arama.trim() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (durum != null && !durum.isBlank()) {
            sql.append(" AND g.durum = ?");
            params.add(durum);
        }
        if (subeId != null) {
            sql.append(" AND (g.cikis_sube_id = ? OR g.varis_sube_id = ?)");
            params.add(subeId);
            params.add(subeId);
        }
        sql.append(" ORDER BY g.olusturma_tarihi DESC");
        return jdbc.query(sql.toString(), shipmentMapper, params.toArray());
    }

    /**
     * v_gonderi_takip view'ı üzerinden zaman çizelgesi hareketlerini getirir.
     */
    public List<GonderiHareket> findMovementsByShipmentId(Long gonderiId) {
        return jdbc.query(
                """
                SELECT h.hareket_id, h.gonderi_id, h.eski_durum, h.yeni_durum,
                       h.sube_id, s.sube_adi, h.aciklama, h.islem_zamani
                FROM gonderi_hareket h
                LEFT JOIN sube s ON s.sube_id = h.sube_id
                WHERE h.gonderi_id = ?
                ORDER BY h.islem_zamani ASC, h.hareket_id ASC
                """,
                (rs, n) -> {
                    GonderiHareket h = new GonderiHareket();
                    h.setHareketId(rs.getLong("hareket_id"));
                    h.setGonderiId(rs.getLong("gonderi_id"));
                    h.setEskiDurum(rs.getString("eski_durum"));
                    h.setYeniDurum(rs.getString("yeni_durum"));
                    long sid = rs.getLong("sube_id");
                    if (!rs.wasNull()) h.setSubeId(sid);
                    h.setSubeAdi(rs.getString("sube_adi"));
                    h.setAciklama(rs.getString("aciklama"));
                    Timestamp ts = rs.getTimestamp("islem_zamani");
                    if (ts != null) h.setIslemZamani(ts.toLocalDateTime());
                    return h;
                },
                gonderiId
        );
    }

    public List<Map<String, Object>> findTrackingViewRows(String takipNo) {
        return jdbc.queryForList(
                "SELECT * FROM v_gonderi_takip WHERE UPPER(takip_no) = UPPER(?) ORDER BY islem_zamani ASC, hareket_id ASC",
                takipNo.trim()
        );
    }

    public List<Map<String, Object>> findActiveDelayedShipments() {
        return jdbc.queryForList("SELECT * FROM v_geciken_gonderiler ORDER BY gecikme_saat DESC");
    }

    public List<Map<String, Object>> findDelayLogs() {
        return jdbc.queryForList(
                """
                SELECT gl.log_id, g.takip_no, g.gonderi_id,
                       COALESCE(uk.ad || ' ' || uk.soyad, '-') AS kurye_ad_soyad,
                       s.sube_adi, gl.gecikme_saat, gl.kayit_zamani
                FROM gecikme_log gl
                JOIN gonderi g ON g.gonderi_id = gl.gonderi_id
                JOIN sube s ON s.sube_id = gl.sube_id
                LEFT JOIN kurye k ON k.kurye_id = gl.kurye_id
                LEFT JOIN kullanici uk ON uk.kullanici_id = k.kullanici_id
                ORDER BY gl.kayit_zamani DESC
                """
        );
    }

    public Optional<Fatura> findInvoiceByShipmentId(Long gonderiId) {
        List<Fatura> list = jdbc.query(
                """
                SELECT f.*, g.takip_no
                FROM fatura f
                JOIN gonderi g ON g.gonderi_id = f.gonderi_id
                WHERE f.gonderi_id = ?
                """,
                (rs, n) -> {
                    Fatura f = new Fatura();
                    f.setFaturaId(rs.getLong("fatura_id"));
                    f.setGonderiId(rs.getLong("gonderi_id"));
                    f.setTakipNo(rs.getString("takip_no"));
                    f.setHesaplananDesi(rs.getBigDecimal("hesaplanan_desi"));
                    f.setKullanilanAgirlikTipi(rs.getString("kullanilan_agirlik_tipi"));
                    f.setMesafeKm(rs.getBigDecimal("mesafe_km"));
                    f.setAraTutar(rs.getBigDecimal("ara_tutar"));
                    f.setIndirimTutari(rs.getBigDecimal("indirim_tutari"));
                    f.setSigortaBedeli(rs.getBigDecimal("sigorta_bedeli"));
                    f.setToplamTutar(rs.getBigDecimal("toplam_tutar"));
                    Timestamp ts = rs.getTimestamp("kesim_tarihi");
                    if (ts != null) f.setKesimTarihi(ts.toLocalDateTime());
                    return f;
                },
                gonderiId
        );
        return list.stream().findFirst();
    }

    public List<Kupon> findCouponsByUser(Long kullaniciId, boolean onlyAvailable) {
        String sql = onlyAvailable
                ? "SELECT * FROM kupon WHERE kullanici_id = ? AND kullanildi_mi = FALSE AND son_kullanma >= CURRENT_TIMESTAMP ORDER BY indirim_orani DESC, son_kullanma ASC"
                : "SELECT * FROM kupon WHERE kullanici_id = ? ORDER BY kullanildi_mi ASC, son_kullanma DESC";
        return jdbc.query(sql, (rs, n) -> {
            Kupon k = new Kupon();
            k.setKuponId(rs.getLong("kupon_id"));
            k.setKullaniciId(rs.getLong("kullanici_id"));
            long kg = rs.getLong("kaynak_gonderi_id");
            if (!rs.wasNull()) k.setKaynakGonderiId(kg);
            long ug = rs.getLong("kullanilan_gonderi_id");
            if (!rs.wasNull()) k.setKullanilanGonderiId(ug);
            k.setKod(rs.getString("kod"));
            k.setIndirimOrani(rs.getBigDecimal("indirim_orani"));
            k.setKullanildiMi(rs.getBoolean("kullanildi_mi"));
            Timestamp sk = rs.getTimestamp("son_kullanma");
            if (sk != null) k.setSonKullanma(sk.toLocalDateTime());
            k.setOlusturmaNedeni(rs.getString("olusturma_nedeni"));
            Timestamp ot = rs.getTimestamp("olusturma_tarihi");
            if (ot != null) k.setOlusturmaTarihi(ot.toLocalDateTime());
            return k;
        }, kullaniciId);
    }

    public Optional<Sigorta> findInsuranceByShipmentId(Long gonderiId) {
        List<Sigorta> list = jdbc.query(
                "SELECT * FROM sigorta WHERE gonderi_id = ?",
                (rs, n) -> {
                    Sigorta s = new Sigorta();
                    s.setSigortaId(rs.getLong("sigorta_id"));
                    s.setGonderiId(rs.getLong("gonderi_id"));
                    s.setBeyanEdilenDeger(rs.getBigDecimal("beyan_edilen_deger"));
                    s.setSigortaBedeli(rs.getBigDecimal("sigorta_bedeli"));
                    Timestamp ts = rs.getTimestamp("kapsam_baslangic");
                    if (ts != null) s.setKapsamBaslangic(ts.toLocalDateTime());
                    return s;
                },
                gonderiId
        );
        return list.stream().findFirst();
    }

    public List<TazminatTalebi> findAllClaims(String durum) {
        String base = """
                SELECT t.*, g.takip_no, s.beyan_edilen_deger, s.sigorta_bedeli,
                       u.ad || ' ' || u.soyad AS musteri_ad_soyad
                FROM tazminat_talebi t
                JOIN gonderi g ON g.gonderi_id = t.gonderi_id
                JOIN sigorta s ON s.sigorta_id = t.sigorta_id
                JOIN kullanici u ON u.kullanici_id = g.gonderen_id
                """;
        RowMapper<TazminatTalebi> mapper = (rs, n) -> {
            TazminatTalebi t = new TazminatTalebi();
            t.setTalepId(rs.getLong("talep_id"));
            t.setGonderiId(rs.getLong("gonderi_id"));
            t.setTakipNo(rs.getString("takip_no"));
            t.setSigortaId(rs.getLong("sigorta_id"));
            t.setMusteriAdSoyad(rs.getString("musteri_ad_soyad"));
            t.setBeyanEdilenDeger(rs.getBigDecimal("beyan_edilen_deger"));
            t.setSigortaBedeli(rs.getBigDecimal("sigorta_bedeli"));
            t.setTalepTutari(rs.getBigDecimal("talep_tutari"));
            t.setDurum(rs.getString("durum"));
            Timestamp ot = rs.getTimestamp("olusturma_zamani");
            if (ot != null) t.setOlusturmaZamani(ot.toLocalDateTime());
            Timestamp kt = rs.getTimestamp("karar_zamani");
            if (kt != null) t.setKararZamani(kt.toLocalDateTime());
            t.setAciklama(rs.getString("aciklama"));
            return t;
        };
        if (durum != null && !durum.isBlank()) {
            return jdbc.query(base + " WHERE t.durum = ? ORDER BY t.olusturma_zamani DESC", mapper, durum);
        }
        return jdbc.query(base + " ORDER BY t.olusturma_zamani DESC", mapper);
    }

    public Optional<TazminatTalebi> findClaimByShipmentId(Long gonderiId) {
        List<TazminatTalebi> list = jdbc.query(
                """
                SELECT t.*, g.takip_no, s.beyan_edilen_deger, s.sigorta_bedeli,
                       u.ad || ' ' || u.soyad AS musteri_ad_soyad
                FROM tazminat_talebi t
                JOIN gonderi g ON g.gonderi_id = t.gonderi_id
                JOIN sigorta s ON s.sigorta_id = t.sigorta_id
                JOIN kullanici u ON u.kullanici_id = g.gonderen_id
                WHERE t.gonderi_id = ?
                """,
                (rs, n) -> {
                    TazminatTalebi t = new TazminatTalebi();
                    t.setTalepId(rs.getLong("talep_id"));
                    t.setGonderiId(rs.getLong("gonderi_id"));
                    t.setTakipNo(rs.getString("takip_no"));
                    t.setSigortaId(rs.getLong("sigorta_id"));
                    t.setMusteriAdSoyad(rs.getString("musteri_ad_soyad"));
                    t.setBeyanEdilenDeger(rs.getBigDecimal("beyan_edilen_deger"));
                    t.setSigortaBedeli(rs.getBigDecimal("sigorta_bedeli"));
                    t.setTalepTutari(rs.getBigDecimal("talep_tutari"));
                    t.setDurum(rs.getString("durum"));
                    Timestamp ot = rs.getTimestamp("olusturma_zamani");
                    if (ot != null) t.setOlusturmaZamani(ot.toLocalDateTime());
                    Timestamp kt = rs.getTimestamp("karar_zamani");
                    if (kt != null) t.setKararZamani(kt.toLocalDateTime());
                    t.setAciklama(rs.getString("aciklama"));
                    return t;
                },
                gonderiId
        );
        return list.stream().findFirst();
    }

    public void updateClaimDecision(Long talepId, String karar, String aciklama) {
        jdbc.update(
                "UPDATE tazminat_talebi SET durum = ?, karar_zamani = CURRENT_TIMESTAMP, aciklama = ? WHERE talep_id = ?",
                karar, aciklama != null && !aciklama.isBlank() ? aciklama.trim() : "Yönetici kararı kaydedildi.", talepId
        );
    }

    public void insertEvaluation(Long gonderiId, Long kuryeId, Long musteriId, int puan,
                                 int hizPuani, int paketDurumPuani, int iletisimPuani, String yorum) {
        jdbc.update(
                """
                INSERT INTO degerlendirme (gonderi_id, kurye_id, musteri_id, puan, hiz_puani, paket_durum_puani, iletisim_puani, yorum)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                gonderiId, kuryeId, musteriId, puan, hizPuani, paketDurumPuani, iletisimPuani,
                yorum != null && !yorum.isBlank() ? yorum.trim() : null
        );
    }

    public Optional<Degerlendirme> findEvaluationByShipmentId(Long gonderiId) {
        List<Degerlendirme> list = jdbc.query(
                """
                SELECT d.*, g.takip_no,
                       uk.ad || ' ' || uk.soyad AS kurye_ad_soyad,
                       um.ad || ' ' || um.soyad AS musteri_ad_soyad
                FROM degerlendirme d
                JOIN gonderi g ON g.gonderi_id = d.gonderi_id
                JOIN kurye k ON k.kurye_id = d.kurye_id
                JOIN kullanici uk ON uk.kullanici_id = k.kullanici_id
                JOIN kullanici um ON um.kullanici_id = d.musteri_id
                WHERE d.gonderi_id = ?
                """,
                (rs, n) -> {
                    Degerlendirme d = new Degerlendirme();
                    d.setDegerlendirmeId(rs.getLong("degerlendirme_id"));
                    d.setGonderiId(rs.getLong("gonderi_id"));
                    d.setTakipNo(rs.getString("takip_no"));
                    d.setKuryeId(rs.getLong("kurye_id"));
                    d.setKuryeAdSoyad(rs.getString("kurye_ad_soyad"));
                    d.setMusteriId(rs.getLong("musteri_id"));
                    d.setMusteriAdSoyad(rs.getString("musteri_ad_soyad"));
                    d.setPuan(rs.getInt("puan"));
                    d.setHizPuani(rs.getInt("hiz_puani"));
                    d.setPaketDurumPuani(rs.getInt("paket_durum_puani"));
                    d.setIletisimPuani(rs.getInt("iletisim_puani"));
                    d.setYorum(rs.getString("yorum"));
                    Timestamp ts = rs.getTimestamp("tarih");
                    if (ts != null) d.setTarih(ts.toLocalDateTime());
                    return d;
                },
                gonderiId
        );
        return list.stream().findFirst();
    }

    /**
     * Yönetici panelinde ticari işlem geçmişini teknik veri tabanı terimlerinden arındırılmış biçimde getirir.
     */
    public List<IslemLog> findRecentActivityLogs(int limit) {
        return jdbc.query(
                """
                SELECT log_id, tablo_adi, islem_tipi, ozet_aciklama, kullanici, zaman
                FROM islem_log
                ORDER BY zaman DESC, log_id DESC
                LIMIT ?
                """,
                (rs, n) -> {
                    IslemLog l = new IslemLog();
                    l.setLogId(rs.getLong("log_id"));
                    String tablo = rs.getString("tablo_adi");
                    l.setKategori(switch (tablo) {
                        case "gonderi" -> "Gönderi Operasyonu";
                        case "kurye" -> "Kurye Yönetimi";
                        case "sube" -> "Şube Yönetimi";
                        default -> "Sistem İşlemi";
                    });
                    String tip = rs.getString("islem_tipi");
                    l.setIslemTipi(switch (tip) {
                        case "INSERT" -> "Yeni Kayıt";
                        case "UPDATE" -> "Güncelleme";
                        case "DELETE" -> "Kaldırma";
                        default -> tip;
                    });
                    l.setOzetAciklama(rs.getString("ozet_aciklama"));
                    l.setKullanici(rs.getString("kullanici"));
                    Timestamp ts = rs.getTimestamp("zaman");
                    if (ts != null) l.setZaman(ts.toLocalDateTime());
                    return l;
                },
                limit
        );
    }
}
