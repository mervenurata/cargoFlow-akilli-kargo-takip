package com.cargoflow.repository;

import com.cargoflow.model.Adres;
import com.cargoflow.model.Kullanici;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

@Repository
public class UserRepository {

    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Kullanici> userMapper = (rs, rowNum) -> {
        Kullanici k = new Kullanici();
        k.setKullaniciId(rs.getLong("kullanici_id"));
        k.setAd(rs.getString("ad"));
        k.setSoyad(rs.getString("soyad"));
        k.setEmail(rs.getString("email"));
        k.setSifreHash(rs.getString("sifre_hash"));
        k.setTelefon(rs.getString("telefon"));
        k.setRol(rs.getString("rol"));
        k.setAktif(rs.getBoolean("aktif"));
        Timestamp ts = rs.getTimestamp("olusturma_tarihi");
        if (ts != null) k.setOlusturmaTarihi(ts.toLocalDateTime());
        return k;
    };

    private final RowMapper<Adres> addressMapper = (rs, rowNum) -> {
        Adres a = new Adres();
        a.setAdresId(rs.getLong("adres_id"));
        a.setKullaniciId(rs.getLong("kullanici_id"));
        a.setBaslik(rs.getString("baslik"));
        a.setMahalle(rs.getString("mahalle"));
        a.setAcikAdres(rs.getString("acik_adres"));
        a.setPostaKodu(rs.getString("posta_kodu"));
        a.setBolgeId(rs.getLong("bolge_id"));
        a.setBolgeAdi(rs.getString("bolge_adi"));
        a.setIl(rs.getString("il"));
        a.setIlce(rs.getString("ilce"));
        return a;
    };

    public Optional<Kullanici> findByEmail(String email) {
        List<Kullanici> list = jdbc.query(
                "SELECT * FROM kullanici WHERE LOWER(email) = LOWER(?)",
                userMapper, email
        );
        return list.stream().findFirst();
    }

    public Optional<Kullanici> findById(Long id) {
        List<Kullanici> list = jdbc.query(
                "SELECT * FROM kullanici WHERE kullanici_id = ?",
                userMapper, id
        );
        return list.stream().findFirst();
    }

    public List<Kullanici> findAll(String rolFilter) {
        if (rolFilter != null && !rolFilter.isBlank()) {
            return jdbc.query(
                    "SELECT * FROM kullanici WHERE rol = ? ORDER BY olusturma_tarihi DESC",
                    userMapper, rolFilter
            );
        }
        return jdbc.query("SELECT * FROM kullanici ORDER BY olusturma_tarihi DESC", userMapper);
    }

    public Long insertUser(String ad, String soyad, String email, String sifreHash, String telefon, String rol) {
        return jdbc.queryForObject(
                """
                INSERT INTO kullanici (ad, soyad, email, sifre_hash, telefon, rol)
                VALUES (?, ?, LOWER(?), ?, ?, ?)
                RETURNING kullanici_id
                """,
                Long.class, ad.trim(), soyad.trim(), email.trim(), sifreHash, telefon, rol
        );
    }

    public void updateUserStatusAndRole(Long kullaniciId, String rol, boolean aktif) {
        jdbc.update("UPDATE kullanici SET rol = ?, aktif = ? WHERE kullanici_id = ?", rol, aktif, kullaniciId);
    }

    public List<Adres> findAddressesByUser(Long kullaniciId) {
        return jdbc.query(
                """
                SELECT a.*, b.bolge_adi, b.il, b.ilce
                FROM adres a
                JOIN bolge b ON b.bolge_id = a.bolge_id
                WHERE a.kullanici_id = ?
                ORDER BY a.adres_id DESC
                """,
                addressMapper, kullaniciId
        );
    }

    public List<Adres> findAddressesByUserAndIl(Long kullaniciId, String il) {
        return jdbc.query(
                """
                SELECT a.*, b.bolge_adi, b.il, b.ilce
                FROM adres a
                JOIN bolge b ON b.bolge_id = a.bolge_id
                WHERE a.kullanici_id = ? AND b.il = ?
                ORDER BY a.adres_id DESC
                """,
                addressMapper, kullaniciId, il
        );
    }

    public Optional<Adres> findAddressById(Long adresId) {
        List<Adres> list = jdbc.query(
                """
                SELECT a.*, b.bolge_adi, b.il, b.ilce
                FROM adres a
                JOIN bolge b ON b.bolge_id = a.bolge_id
                WHERE a.adres_id = ?
                """,
                addressMapper, adresId
        );
        return list.stream().findFirst();
    }

    public Long insertAddress(Long kullaniciId, String baslik, String mahalle, String acikAdres, String postaKodu, Long bolgeId) {
        return jdbc.queryForObject(
                """
                INSERT INTO adres (kullanici_id, baslik, mahalle, acik_adres, posta_kodu, bolge_id)
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING adres_id
                """,
                Long.class, kullaniciId, baslik.trim(), mahalle.trim(), acikAdres.trim(), postaKodu.trim(), bolgeId
        );
    }

    public void deleteAddress(Long adresId, Long kullaniciId) {
        jdbc.update("DELETE FROM adres WHERE adres_id = ? AND kullanici_id = ?", adresId, kullaniciId);
    }
}
