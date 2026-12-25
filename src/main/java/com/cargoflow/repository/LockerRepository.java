package com.cargoflow.repository;

import com.cargoflow.model.Dolap;
import com.cargoflow.model.DolapGoz;
import com.cargoflow.model.DolapGozKapasite;
import com.cargoflow.model.DolapTeslim;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.List;
import java.util.Optional;

@Repository
public class LockerRepository {

    private final JdbcTemplate jdbc;

    public LockerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Dolap> lockerMapper = (rs, n) -> {
        Dolap d = new Dolap();
        d.setDolapId(rs.getLong("dolap_id"));
        d.setDolapAdi(rs.getString("dolap_adi"));
        d.setKonumAciklama(rs.getString("konum_aciklama"));
        d.setBolgeId(rs.getLong("bolge_id"));
        d.setBolgeAdi(rs.getString("bolge_adi"));
        d.setIl(rs.getString("il"));
        d.setIlce(rs.getString("ilce"));
        d.setSubeId(rs.getLong("sube_id"));
        d.setSubeAdi(rs.getString("sube_adi"));
        d.setAktif(rs.getBoolean("aktif"));
        d.setToplamGoz(rs.getInt("toplam_goz"));
        d.setBosGoz(rs.getInt("bos_goz"));
        d.setDolulukYuzdesi(rs.getBigDecimal("doluluk_yuzdesi"));
        return d;
    };

    private final RowMapper<DolapGozKapasite> capMapper = (rs, n) -> {
        DolapGozKapasite c = new DolapGozKapasite();
        c.setDolapId(rs.getLong("dolap_id"));
        c.setDolapAdi(rs.getString("dolap_adi"));
        c.setGozBoyutu(rs.getString("goz_boyutu"));
        c.setToplamGoz(rs.getInt("toplam_goz"));
        c.setBosGoz(rs.getInt("bos_goz"));
        c.setDoluGoz(rs.getInt("dolu_veya_rezerve_goz"));
        c.setDolulukYuzdesi(rs.getBigDecimal("doluluk_yuzdesi"));
        c.setMaksEnCm(rs.getBigDecimal("maks_en_cm"));
        c.setMaksBoyCm(rs.getBigDecimal("maks_boy_cm"));
        c.setMaksYukseklikCm(rs.getBigDecimal("maks_yukseklik_cm"));
        return c;
    };

    private final RowMapper<DolapGoz> compartmentMapper = (rs, n) -> {
        DolapGoz g = new DolapGoz();
        g.setGozId(rs.getLong("goz_id"));
        g.setDolapId(rs.getLong("dolap_id"));
        g.setGozKodu(rs.getString("goz_kodu"));
        g.setGozBoyutu(rs.getString("goz_boyutu"));
        g.setDurum(rs.getString("durum"));
        long gid = rs.getLong("aktif_gonderi_id");
        if (!rs.wasNull()) g.setAktifGonderiId(gid);
        g.setAktifTakipNo(rs.getString("aktif_takip_no"));
        g.setAliciAd(rs.getString("alici_ad"));
        g.setTeslimDurum(rs.getString("teslim_durum"));
        Timestamp ts = rs.getTimestamp("pin_son_kullanma");
        if (ts != null) g.setPinSonKullanma(ts.toLocalDateTime());
        return g;
    };

    private final RowMapper<DolapTeslim> deliveryMapper = (rs, n) -> {
        DolapTeslim dt = new DolapTeslim();
        dt.setTeslimId(rs.getLong("teslim_id"));
        dt.setGonderiId(rs.getLong("gonderi_id"));
        dt.setTakipNo(rs.getString("takip_no"));
        dt.setDolapId(rs.getLong("dolap_id"));
        dt.setDolapAdi(rs.getString("dolap_adi"));
        dt.setKonumAciklama(rs.getString("konum_aciklama"));
        long gozId = rs.getLong("goz_id");
        if (!rs.wasNull()) dt.setGozId(gozId);
        dt.setGozKodu(rs.getString("goz_kodu"));
        dt.setGozBoyutu(rs.getString("goz_boyutu"));
        dt.setDurum(rs.getString("durum"));
        Timestamp psk = rs.getTimestamp("pin_son_kullanma");
        if (psk != null) dt.setPinSonKullanma(psk.toLocalDateTime());
        dt.setHataliDenemeSayisi(rs.getInt("hatali_deneme_sayisi"));
        dt.setAlindiMi(rs.getBoolean("alindi_mi"));
        Timestamp yz = rs.getTimestamp("yerlestirme_zamani");
        if (yz != null) dt.setYerlestirmeZamani(yz.toLocalDateTime());
        Timestamp tz = rs.getTimestamp("teslim_alma_zamani");
        if (tz != null) dt.setTeslimAlmaZamani(tz.toLocalDateTime());
        return dt;
    };

    public List<Dolap> findAllLockers() {
        return jdbc.query(
                """
                SELECT d.dolap_id, d.dolap_adi, d.konum_aciklama, d.bolge_id,
                       b.bolge_adi, b.il, b.ilce, d.sube_id, s.sube_adi, d.aktif,
                       COALESCE(SUM(dgk.toplam_goz), 0) AS toplam_goz,
                       COALESCE(SUM(dgk.bos_goz), 0) AS bos_goz,
                       COALESCE(ROUND(SUM(dgk.toplam_goz - dgk.bos_goz)::NUMERIC * 100.0 / NULLIF(SUM(dgk.toplam_goz), 0), 2), 0.00) AS doluluk_yuzdesi
                FROM dolap d
                JOIN bolge b ON b.bolge_id = d.bolge_id
                JOIN sube s ON s.sube_id = d.sube_id
                LEFT JOIN dolap_goz_kapasite dgk ON dgk.dolap_id = d.dolap_id
                GROUP BY d.dolap_id, d.dolap_adi, d.konum_aciklama, d.bolge_id,
                         b.bolge_adi, b.il, b.ilce, d.sube_id, s.sube_adi, d.aktif
                ORDER BY d.dolap_id
                """,
                lockerMapper
        );
    }

    /**
     * Varış şubesine ve paket boyutlarına göre akıllı filtrelenmiş dolapları döndürür.
     */
    public List<Dolap> findEligibleLockersForDestination(Long varisSubeId, String gozBoyutu,
                                                         BigDecimal enCm, BigDecimal boyCm, BigDecimal yukseklikCm) {
        if (gozBoyutu == null || gozBoyutu.isBlank()) {
            return jdbc.query(
                    """
                    SELECT d.dolap_id, d.dolap_adi, d.konum_aciklama, d.bolge_id,
                           b.bolge_adi, b.il, b.ilce, d.sube_id, s.sube_adi, d.aktif,
                           COALESCE(SUM(dgk.toplam_goz), 0) AS toplam_goz,
                           COALESCE(SUM(dgk.bos_goz), 0) AS bos_goz,
                           COALESCE(ROUND(SUM(dgk.toplam_goz - dgk.bos_goz)::NUMERIC * 100.0 / NULLIF(SUM(dgk.toplam_goz), 0), 2), 0.00) AS doluluk_yuzdesi
                    FROM dolap d
                    JOIN bolge b ON b.bolge_id = d.bolge_id
                    JOIN sube s ON s.sube_id = d.sube_id
                    JOIN dolap_goz_kapasite dgk ON dgk.dolap_id = d.dolap_id
                    WHERE d.aktif = TRUE AND d.sube_id = ?
                    GROUP BY d.dolap_id, d.dolap_adi, d.konum_aciklama, d.bolge_id,
                             b.bolge_adi, b.il, b.ilce, d.sube_id, s.sube_adi, d.aktif
                    ORDER BY bos_goz DESC, d.dolap_adi
                    """,
                    lockerMapper, varisSubeId
            );
        }

        return jdbc.query(
                """
                SELECT d.dolap_id, d.dolap_adi, d.konum_aciklama, d.bolge_id,
                       b.bolge_adi, b.il, b.ilce, d.sube_id, s.sube_adi, d.aktif,
                       dgk.toplam_goz,
                       dgk.bos_goz,
                       ROUND((dgk.toplam_goz - dgk.bos_goz)::NUMERIC * 100.0 / NULLIF(dgk.toplam_goz, 0), 2) AS doluluk_yuzdesi
                FROM dolap d
                JOIN bolge b ON b.bolge_id = d.bolge_id
                JOIN sube s ON s.sube_id = d.sube_id
                JOIN dolap_goz_kapasite dgk ON dgk.dolap_id = d.dolap_id
                WHERE d.aktif = TRUE
                  AND d.sube_id = ?
                  AND dgk.goz_boyutu = ?
                  AND (? IS NULL OR (dgk.maks_en_cm >= ? AND dgk.maks_boy_cm >= ? AND dgk.maks_yukseklik_cm >= ?))
                ORDER BY dgk.bos_goz DESC, d.dolap_adi
                """,
                lockerMapper, varisSubeId, gozBoyutu,
                enCm, enCm, boyCm, yukseklikCm
        );
    }

    public List<DolapGozKapasite> findCapacitiesFromView(Long dolapId) {
        if (dolapId != null) {
            return jdbc.query("SELECT * FROM v_dolap_doluluk WHERE dolap_id = ? ORDER BY goz_boyutu", capMapper, dolapId);
        }
        return jdbc.query("SELECT * FROM v_dolap_doluluk ORDER BY dolap_id, goz_boyutu", capMapper);
    }

    public List<DolapGoz> findCompartmentsByLocker(Long dolapId) {
        return jdbc.query(
                """
                SELECT gz.goz_id, gz.dolap_id, gz.goz_kodu, gz.goz_boyutu, gz.durum,
                       dt.gonderi_id AS aktif_gonderi_id,
                       g.takip_no AS aktif_takip_no,
                       g.alici_ad,
                       dt.durum AS teslim_durum,
                       dt.pin_son_kullanma
                FROM dolap_goz gz
                LEFT JOIN dolap_teslim dt ON dt.goz_id = gz.goz_id
                     AND dt.durum IN ('REZERVE', 'YERLESTIRILDI', 'SURESI_DOLDU')
                LEFT JOIN gonderi g ON g.gonderi_id = dt.gonderi_id
                WHERE gz.dolap_id = ?
                ORDER BY
                    CASE gz.goz_boyutu WHEN 'KUCUK' THEN 1 WHEN 'ORTA' THEN 2 ELSE 3 END,
                    gz.goz_kodu
                """,
                compartmentMapper, dolapId
        );
    }

    public Optional<DolapTeslim> findDeliveryByShipmentId(Long gonderiId) {
        List<DolapTeslim> list = jdbc.query(
                """
                SELECT dt.*, g.takip_no, d.dolap_adi, d.konum_aciklama, gz.goz_kodu
                FROM dolap_teslim dt
                JOIN gonderi g ON g.gonderi_id = dt.gonderi_id
                JOIN dolap d ON d.dolap_id = dt.dolap_id
                LEFT JOIN dolap_goz gz ON gz.goz_id = dt.goz_id
                WHERE dt.gonderi_id = ?
                """,
                deliveryMapper, gonderiId
        );
        return list.stream().findFirst();
    }

    public List<DolapTeslim> findActiveDeliveriesByCustomer(Long kullaniciId) {
        return jdbc.query(
                """
                SELECT dt.*, g.takip_no, d.dolap_adi, d.konum_aciklama, gz.goz_kodu
                FROM dolap_teslim dt
                JOIN gonderi g ON g.gonderi_id = dt.gonderi_id
                JOIN dolap d ON d.dolap_id = dt.dolap_id
                LEFT JOIN dolap_goz gz ON gz.goz_id = dt.goz_id
                WHERE g.gonderen_id = ?
                ORDER BY dt.olusturma_zamani DESC
                """,
                deliveryMapper, kullaniciId
        );
    }

    public Long insertLocker(String dolapAdi, String konumAciklama, Long bolgeId, Long subeId,
                             int kucukSayi, int ortaSayi, int buyukSayi) {
        Long dolapId = jdbc.queryForObject(
                "INSERT INTO dolap (dolap_adi, konum_aciklama, bolge_id, sube_id) VALUES (?, ?, ?, ?) RETURNING dolap_id",
                Long.class, dolapAdi.trim(), konumAciklama.trim(), bolgeId, subeId
        );
        jdbc.update(
                """
                INSERT INTO dolap_goz_kapasite (dolap_id, goz_boyutu, toplam_goz, bos_goz, maks_en_cm, maks_boy_cm, maks_yukseklik_cm)
                VALUES (?, 'KUCUK', ?, ?, 30, 35, 20),
                       (?, 'ORTA',  ?, ?, 45, 50, 35),
                       (?, 'BUYUK', ?, ?, 60, 70, 55)
                """,
                dolapId, kucukSayi, kucukSayi,
                dolapId, ortaSayi, ortaSayi,
                dolapId, buyukSayi, buyukSayi
        );
        for (int i = 1; i <= kucukSayi; i++) {
            jdbc.update("INSERT INTO dolap_goz (dolap_id, goz_kodu, goz_boyutu, durum) VALUES (?, ?, 'KUCUK', 'BOS')",
                    dolapId, String.format("K-%02d", i));
        }
        for (int i = 1; i <= ortaSayi; i++) {
            jdbc.update("INSERT INTO dolap_goz (dolap_id, goz_kodu, goz_boyutu, durum) VALUES (?, ?, 'ORTA', 'BOS')",
                    dolapId, String.format("O-%02d", i));
        }
        for (int i = 1; i <= buyukSayi; i++) {
            jdbc.update("INSERT INTO dolap_goz (dolap_id, goz_kodu, goz_boyutu, durum) VALUES (?, ?, 'BUYUK', 'BOS')",
                    dolapId, String.format("B-%02d", i));
        }
        return dolapId;
    }

    public void updateLockerStatus(Long dolapId, boolean aktif) {
        jdbc.update("UPDATE dolap SET aktif = ? WHERE dolap_id = ?", aktif, dolapId);
    }

    public void callPlaceInLocker(Long gonderiId) {
        jdbc.execute((ConnectionCallback<Void>) con -> {
            try (CallableStatement cs = con.prepareCall("CALL sp_dolaba_yerlestir(?)")) {
                cs.setLong(1, gonderiId);
                cs.execute();
                return null;
            }
        });
    }

    public void callCollectFromLocker(Long gonderiId, String pin) {
        jdbc.execute((ConnectionCallback<Void>) con -> {
            try (CallableStatement cs = con.prepareCall("CALL sp_dolaptan_teslim_al(?, ?)")) {
                cs.setLong(1, gonderiId);
                cs.setString(2, pin);
                cs.execute();
                return null;
            }
        });
    }

    public String callRegeneratePin(Long gonderiId) {
        return jdbc.execute((ConnectionCallback<String>) con -> {
            try (CallableStatement cs = con.prepareCall("CALL sp_dolap_pin_yenile(?, ?)")) {
                cs.setLong(1, gonderiId);
                cs.registerOutParameter(2, Types.VARCHAR);
                cs.execute();
                return cs.getString(2);
            }
        });
    }

    public int callExpirePins() {
        Integer count = jdbc.execute((ConnectionCallback<Integer>) con -> {
            try (CallableStatement cs = con.prepareCall("CALL sp_suresi_dolan_pinleri_isle(?)")) {
                cs.registerOutParameter(1, Types.INTEGER);
                cs.execute();
                return cs.getInt(1);
            }
        });
        return count != null ? count : 0;
    }

    public void incrementFailedPinAttempt(Long gonderiId) {
        jdbc.update("UPDATE dolap_teslim SET hatali_deneme_sayisi = hatali_deneme_sayisi + 1 WHERE gonderi_id = ?", gonderiId);
    }
}
