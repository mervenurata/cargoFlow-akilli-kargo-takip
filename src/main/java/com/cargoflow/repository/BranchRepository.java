package com.cargoflow.repository;

import com.cargoflow.model.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public class BranchRepository {

    private final JdbcTemplate jdbc;

    public BranchRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private final RowMapper<Bolge> regionMapper = (rs, n) -> {
        Bolge b = new Bolge();
        b.setBolgeId(rs.getLong("bolge_id"));
        b.setBolgeAdi(rs.getString("bolge_adi"));
        b.setIl(rs.getString("il"));
        b.setIlce(rs.getString("ilce"));
        return b;
    };

    private final RowMapper<Sube> branchMapper = (rs, n) -> {
        Sube s = new Sube();
        s.setSubeId(rs.getLong("sube_id"));
        s.setSubeAdi(rs.getString("sube_adi"));
        s.setAdres(rs.getString("adres"));
        s.setTelefon(rs.getString("telefon"));
        s.setBolgeId(rs.getLong("bolge_id"));
        s.setBolgeAdi(rs.getString("bolge_adi"));
        s.setIl(rs.getString("il"));
        s.setIlce(rs.getString("ilce"));
        s.setPerformansPuani(rs.getBigDecimal("performans_puani"));
        s.setAktif(rs.getBoolean("aktif"));
        return s;
    };

    private final RowMapper<SubeMesafe> distanceMapper = (rs, n) -> {
        SubeMesafe m = new SubeMesafe();
        m.setSubeAId(rs.getLong("sube_a_id"));
        m.setSubeAAdi(rs.getString("sube_a_adi"));
        m.setSubeBId(rs.getLong("sube_b_id"));
        m.setSubeBAdi(rs.getString("sube_b_adi"));
        m.setMesafeKm(rs.getBigDecimal("mesafe_km"));
        return m;
    };

    private final RowMapper<Arac> vehicleMapper = (rs, n) -> {
        Arac a = new Arac();
        a.setAracId(rs.getLong("arac_id"));
        a.setPlaka(rs.getString("plaka"));
        a.setTip(rs.getString("tip"));
        a.setKapasiteDesi(rs.getBigDecimal("kapasite_desi"));
        a.setSubeId(rs.getLong("sube_id"));
        a.setSubeAdi(rs.getString("sube_adi"));
        a.setAktif(rs.getBoolean("aktif"));
        return a;
    };

    private final RowMapper<Tarife> tariffMapper = (rs, n) -> {
        Tarife t = new Tarife();
        t.setTarifeId(rs.getLong("tarife_id"));
        t.setTarifeAdi(rs.getString("tarife_adi"));
        t.setMinDesi(rs.getBigDecimal("min_desi"));
        t.setMaxDesi(rs.getBigDecimal("max_desi"));
        t.setBirimFiyat(rs.getBigDecimal("birim_fiyat"));
        t.setKmKatsayi(rs.getBigDecimal("km_katsayi"));
        t.setAktif(rs.getBoolean("aktif"));
        return t;
    };

    // --- BÖLGELER ---
    public List<Bolge> findAllRegions() {
        return jdbc.query("SELECT * FROM bolge ORDER BY il, ilce, bolge_adi", regionMapper);
    }

    public List<Bolge> findRegionsByIl(String il) {
        return jdbc.query("SELECT * FROM bolge WHERE il = ? ORDER BY ilce, bolge_adi", regionMapper, il);
    }

    public Long insertRegion(String bolgeAdi, String il, String ilce) {
        return jdbc.queryForObject(
                "INSERT INTO bolge (bolge_adi, il, ilce) VALUES (?, ?, ?) RETURNING bolge_id",
                Long.class, bolgeAdi.trim(), il.trim(), ilce.trim()
        );
    }

    public void updateRegion(Long bolgeId, String bolgeAdi, String il, String ilce) {
        jdbc.update("UPDATE bolge SET bolge_adi = ?, il = ?, ilce = ? WHERE bolge_id = ?",
                bolgeAdi.trim(), il.trim(), ilce.trim(), bolgeId);
    }

    public void deleteRegion(Long bolgeId) {
        jdbc.update("DELETE FROM bolge WHERE bolge_id = ?", bolgeId);
    }

    // --- ŞUBELER ---
    public List<Sube> findAllBranches() {
        return jdbc.query(
                """
                SELECT s.*, b.bolge_adi, b.il, b.ilce
                FROM sube s
                JOIN bolge b ON b.bolge_id = s.bolge_id
                ORDER BY s.sube_id
                """,
                branchMapper
        );
    }

    public List<Sube> findActiveBranches() {
        return jdbc.query(
                """
                SELECT s.*, b.bolge_adi, b.il, b.ilce
                FROM sube s
                JOIN bolge b ON b.bolge_id = s.bolge_id
                WHERE s.aktif = TRUE
                ORDER BY b.il, s.sube_adi
                """,
                branchMapper
        );
    }

    public Optional<Sube> findBranchById(Long subeId) {
        List<Sube> list = jdbc.query(
                """
                SELECT s.*, b.bolge_adi, b.il, b.ilce
                FROM sube s
                JOIN bolge b ON b.bolge_id = s.bolge_id
                WHERE s.sube_id = ?
                """,
                branchMapper, subeId
        );
        return list.stream().findFirst();
    }

    public Long insertBranch(String subeAdi, String adres, String telefon, Long bolgeId) {
        return jdbc.queryForObject(
                "INSERT INTO sube (sube_adi, adres, telefon, bolge_id) VALUES (?, ?, ?, ?) RETURNING sube_id",
                Long.class, subeAdi.trim(), adres.trim(), telefon, bolgeId
        );
    }

    public void updateBranch(Long subeId, String subeAdi, String adres, String telefon, Long bolgeId, boolean aktif) {
        jdbc.update(
                "UPDATE sube SET sube_adi = ?, adres = ?, telefon = ?, bolge_id = ?, aktif = ? WHERE sube_id = ?",
                subeAdi.trim(), adres.trim(), telefon, bolgeId, aktif, subeId
        );
    }

    public void deleteBranch(Long subeId) {
        jdbc.update("DELETE FROM sube WHERE sube_id = ?", subeId);
    }

    // --- ŞUBE MESAFELERİ ---
    public List<SubeMesafe> findAllDistances() {
        return jdbc.query(
                """
                SELECT m.sube_a_id, sa.sube_adi AS sube_a_adi,
                       m.sube_b_id, sb.sube_adi AS sube_b_adi,
                       m.mesafe_km
                FROM sube_mesafe m
                JOIN sube sa ON sa.sube_id = m.sube_a_id
                JOIN sube sb ON sb.sube_id = m.sube_b_id
                ORDER BY sa.sube_adi, sb.sube_adi
                """,
                distanceMapper
        );
    }

    public void upsertDistance(Long subeAId, Long subeBId, BigDecimal mesafeKm) {
        Long a = Math.min(subeAId, subeBId);
        Long b = Math.max(subeAId, subeBId);
        int updated = jdbc.update(
                "UPDATE sube_mesafe SET mesafe_km = ? WHERE (sube_a_id = ? AND sube_b_id = ?) OR (sube_a_id = ? AND sube_b_id = ?)",
                mesafeKm, a, b, b, a
        );
        if (updated == 0) {
            jdbc.update("INSERT INTO sube_mesafe (sube_a_id, sube_b_id, mesafe_km) VALUES (?, ?, ?)", a, b, mesafeKm);
        }
    }

    public void deleteDistance(Long subeAId, Long subeBId) {
        jdbc.update("DELETE FROM sube_mesafe WHERE sube_a_id = ? AND sube_b_id = ?", subeAId, subeBId);
    }

    // --- ARAÇLAR ---
    public List<Arac> findAllVehicles() {
        return jdbc.query(
                """
                SELECT a.*, s.sube_adi
                FROM arac a
                JOIN sube s ON s.sube_id = a.sube_id
                ORDER BY a.arac_id
                """,
                vehicleMapper
        );
    }

    public Long insertVehicle(String plaka, String tip, BigDecimal kapasiteDesi, Long subeId) {
        return jdbc.queryForObject(
                "INSERT INTO arac (plaka, tip, kapasite_desi, sube_id) VALUES (?, ?, ?, ?) RETURNING arac_id",
                Long.class, plaka.trim().toUpperCase().replaceAll("\\s+", " "), tip, kapasiteDesi, subeId
        );
    }

    public void updateVehicle(Long aracId, String plaka, String tip, BigDecimal kapasiteDesi, Long subeId, boolean aktif) {
        jdbc.update(
                "UPDATE arac SET plaka = ?, tip = ?, kapasite_desi = ?, sube_id = ?, aktif = ? WHERE arac_id = ?",
                plaka.trim().toUpperCase().replaceAll("\\s+", " "), tip, kapasiteDesi, subeId, aktif, aracId
        );
    }

    public void deleteVehicle(Long aracId) {
        jdbc.update("DELETE FROM arac WHERE arac_id = ?", aracId);
    }

    // --- TARİFELER ---
    public List<Tarife> findAllTariffs() {
        return jdbc.query("SELECT * FROM tarife ORDER BY min_desi ASC", tariffMapper);
    }

    public Long insertTariff(String tarifeAdi, BigDecimal minDesi, BigDecimal maxDesi, BigDecimal birimFiyat, BigDecimal kmKatsayi) {
        return jdbc.queryForObject(
                "INSERT INTO tarife (tarife_adi, min_desi, max_desi, birim_fiyat, km_katsayi) VALUES (?, ?, ?, ?, ?) RETURNING tarife_id",
                Long.class, tarifeAdi.trim(), minDesi, maxDesi, birimFiyat, kmKatsayi
        );
    }

    public void updateTariff(Long tarifeId, String tarifeAdi, BigDecimal minDesi, BigDecimal maxDesi,
                             BigDecimal birimFiyat, BigDecimal kmKatsayi, boolean aktif) {
        jdbc.update(
                "UPDATE tarife SET tarife_adi = ?, min_desi = ?, max_desi = ?, birim_fiyat = ?, km_katsayi = ?, aktif = ? WHERE tarife_id = ?",
                tarifeAdi.trim(), minDesi, maxDesi, birimFiyat, kmKatsayi, aktif, tarifeId
        );
    }

    public void deleteTariff(Long tarifeId) {
        jdbc.update("DELETE FROM tarife WHERE tarife_id = ?", tarifeId);
    }
}
