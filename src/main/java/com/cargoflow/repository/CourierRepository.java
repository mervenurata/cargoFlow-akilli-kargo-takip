package com.cargoflow.repository;

import com.cargoflow.model.Degerlendirme;
import com.cargoflow.model.Kurye;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class CourierRepository {

    private final JdbcTemplate jdbc;

    public CourierRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Kurye> courierMapper = (rs, n) -> {
        Kurye k = new Kurye();
        k.setKuryeId(rs.getLong("kurye_id"));
        k.setKullaniciId(rs.getLong("kullanici_id"));
        k.setKuryeAdSoyad(rs.getString("kurye_ad_soyad"));
        k.setEmail(rs.getString("email"));
        k.setTelefon(rs.getString("telefon"));
        k.setSubeId(rs.getLong("sube_id"));
        k.setSubeAdi(rs.getString("sube_adi"));
        k.setBolgeId(rs.getLong("bolge_id"));
        k.setBolgeAdi(rs.getString("bolge_adi"));
        k.setIl(rs.getString("il"));
        k.setIlce(rs.getString("ilce"));
        long aracId = rs.getLong("arac_id");
        if (!rs.wasNull()) k.setAracId(aracId);
        k.setAracPlaka(rs.getString("arac_plaka"));
        k.setAracTipi(rs.getString("arac_tipi"));
        k.setGunlukKapasite(rs.getInt("gunluk_kapasite"));
        k.setMevcutYuk(rs.getInt("mevcut_yuk"));
        k.setKalanKapasite(rs.getInt("kalan_kapasite"));
        k.setDolulukYuzdesi(rs.getBigDecimal("doluluk_yuzdesi"));
        k.setPerformansPuani(rs.getBigDecimal("performans_puani"));
        k.setAktif(rs.getBoolean("aktif"));
        k.setTamamlananTeslimat(rs.getLong("tamamlanan_teslimat"));
        k.setDegerlendirmeSayisi(rs.getLong("degerlendirme_sayisi"));
        k.setOrtalamaMusteriPuani(rs.getBigDecimal("ortalama_musteri_puani"));
        return k;
    };

    private final RowMapper<Degerlendirme> evalMapper = (rs, n) -> {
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
    };

    public List<Kurye> findAllFromView() {
        return jdbc.query("SELECT * FROM v_kurye_yuk_durumu ORDER BY sube_id, kurye_id", courierMapper);
    }

    public Optional<Kurye> findByKullaniciId(Long kullaniciId) {
        List<Kurye> list = jdbc.query(
                "SELECT * FROM v_kurye_yuk_durumu WHERE kullanici_id = ?",
                courierMapper, kullaniciId
        );
        return list.stream().findFirst();
    }

    public Optional<Kurye> findById(Long kuryeId) {
        List<Kurye> list = jdbc.query(
                "SELECT * FROM v_kurye_yuk_durumu WHERE kurye_id = ?",
                courierMapper, kuryeId
        );
        return list.stream().findFirst();
    }

    public Long insertCourier(Long kullaniciId, Long subeId, Long bolgeId, Long aracId, int gunlukKapasite) {
        return jdbc.queryForObject(
                """
                INSERT INTO kurye (kullanici_id, sube_id, bolge_id, arac_id, gunluk_kapasite)
                VALUES (?, ?, ?, ?, ?)
                RETURNING kurye_id
                """,
                Long.class, kullaniciId, subeId, bolgeId, aracId, gunlukKapasite
        );
    }

    public void updateCourier(Long kuryeId, Long subeId, Long bolgeId, Long aracId, int gunlukKapasite, boolean aktif) {
        jdbc.update(
                "UPDATE kurye SET sube_id = ?, bolge_id = ?, arac_id = ?, gunluk_kapasite = ?, aktif = ? WHERE kurye_id = ?",
                subeId, bolgeId, aracId, gunlukKapasite, aktif, kuryeId
        );
    }

    public void deleteCourier(Long kuryeId) {
        jdbc.update("DELETE FROM kurye WHERE kurye_id = ?", kuryeId);
    }

    /**
     * sp_kurye_performans stored procedure çağrısı.
     */
    public Map<String, Object> callCourierPerformance(Long kuryeId) {
        return jdbc.execute((ConnectionCallback<Map<String, Object>>) con -> {
            try (CallableStatement cs = con.prepareCall("CALL sp_kurye_performans(?, ?, ?, ?, ?, ?)")) {
                cs.setLong(1, kuryeId);
                cs.registerOutParameter(2, Types.BIGINT);
                cs.registerOutParameter(3, Types.NUMERIC);
                cs.registerOutParameter(4, Types.BIGINT);
                cs.registerOutParameter(5, Types.NUMERIC);
                cs.registerOutParameter(6, Types.NUMERIC);
                cs.execute();

                Map<String, Object> result = new HashMap<>();
                result.put("teslimSayisi", cs.getLong(2));
                result.put("ortTeslimSaat", cs.getBigDecimal(3) != null ? cs.getBigDecimal(3) : BigDecimal.ZERO);
                result.put("gecikmeSayisi", cs.getLong(4));
                result.put("performansPuani", cs.getBigDecimal(5) != null ? cs.getBigDecimal(5) : BigDecimal.ZERO);
                result.put("ortMusteriPuani", cs.getBigDecimal(6) != null ? cs.getBigDecimal(6) : BigDecimal.ZERO);
                return result;
            }
        });
    }

    public List<Degerlendirme> findEvaluationsByCourier(Long kuryeId) {
        return jdbc.query(
                """
                SELECT d.*, g.takip_no,
                       uk.ad || ' ' || uk.soyad AS kurye_ad_soyad,
                       um.ad || ' ' || um.soyad AS musteri_ad_soyad
                FROM degerlendirme d
                JOIN gonderi g ON g.gonderi_id = d.gonderi_id
                JOIN kurye k ON k.kurye_id = d.kurye_id
                JOIN kullanici uk ON uk.kullanici_id = k.kullanici_id
                JOIN kullanici um ON um.kullanici_id = d.musteri_id
                WHERE d.kurye_id = ?
                ORDER BY d.tarih DESC
                """,
                evalMapper, kuryeId
        );
    }

    public List<Degerlendirme> findAllEvaluations() {
        return jdbc.query(
                """
                SELECT d.*, g.takip_no,
                       uk.ad || ' ' || uk.soyad AS kurye_ad_soyad,
                       um.ad || ' ' || um.soyad AS musteri_ad_soyad
                FROM degerlendirme d
                JOIN gonderi g ON g.gonderi_id = d.gonderi_id
                JOIN kurye k ON k.kurye_id = d.kurye_id
                JOIN kullanici uk ON uk.kullanici_id = k.kullanici_id
                JOIN kullanici um ON um.kullanici_id = d.musteri_id
                ORDER BY d.tarih DESC
                """,
                evalMapper
        );
    }
}
