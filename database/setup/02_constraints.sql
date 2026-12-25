-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 02_constraints.sql : UNIQUE, CHECK ve FOREIGN KEY Kısıtları
-- ============================================================================

-- ---- KULLANICI KISITLARI ----
ALTER TABLE kullanici
    ADD CONSTRAINT uq_kullanici_email UNIQUE (email),
    ADD CONSTRAINT chk_kullanici_rol CHECK (rol IN ('MUSTERI', 'KURYE', 'ADMIN')),
    ADD CONSTRAINT chk_kullanici_ad_rakam CHECK (ad !~ '[0-9]'),
    ADD CONSTRAINT chk_kullanici_soyad_rakam CHECK (soyad !~ '[0-9]'),
    ADD CONSTRAINT chk_kullanici_telefon CHECK (telefon ~ '^5[0-9]{2}-[0-9]{3}-[0-9]{4}$');

-- ---- BÖLGE KISITLARI ----
ALTER TABLE bolge
    ADD CONSTRAINT uq_bolge_il_ilce_ad UNIQUE (il, ilce, bolge_adi);

-- ---- ŞUBE KISITLARI ----
ALTER TABLE sube
    ADD CONSTRAINT uq_sube_adi UNIQUE (sube_adi),
    ADD CONSTRAINT fk_sube_bolge FOREIGN KEY (bolge_id) REFERENCES bolge(bolge_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_sube_telefon CHECK (telefon ~ '^5[0-9]{2}-[0-9]{3}-[0-9]{4}$'),
    ADD CONSTRAINT chk_sube_performans CHECK (performans_puani BETWEEN 0 AND 100);

-- ---- ŞUBE MESAFE KISITLARI ----
ALTER TABLE sube_mesafe
    ADD CONSTRAINT fk_mesafe_sube_a FOREIGN KEY (sube_a_id) REFERENCES sube(sube_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_mesafe_sube_b FOREIGN KEY (sube_b_id) REFERENCES sube(sube_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_mesafe_farkli_sube CHECK (sube_a_id <> sube_b_id),
    ADD CONSTRAINT chk_mesafe_pozitif CHECK (mesafe_km > 0);

-- ---- ARAÇ KISITLARI ----
ALTER TABLE arac
    ADD CONSTRAINT uq_arac_plaka UNIQUE (plaka),
    ADD CONSTRAINT fk_arac_sube FOREIGN KEY (sube_id) REFERENCES sube(sube_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_arac_plaka_format CHECK (plaka ~ '^(0[1-9]|[1-7][0-9]|8[0-1]) [A-Z]{1,3} [0-9]{2,4}$'),
    ADD CONSTRAINT chk_arac_tip CHECK (tip IN ('MOTOSIKLET', 'PANELVAN', 'KAMYONET', 'KAMYON')),
    ADD CONSTRAINT chk_arac_kapasite CHECK (kapasite_desi > 0);

-- ---- KURYE KISITLARI ----
ALTER TABLE kurye
    ADD CONSTRAINT uq_kurye_kullanici UNIQUE (kullanici_id),
    ADD CONSTRAINT fk_kurye_kullanici FOREIGN KEY (kullanici_id) REFERENCES kullanici(kullanici_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_kurye_sube FOREIGN KEY (sube_id) REFERENCES sube(sube_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_kurye_bolge FOREIGN KEY (bolge_id) REFERENCES bolge(bolge_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_kurye_arac FOREIGN KEY (arac_id) REFERENCES arac(arac_id) ON DELETE SET NULL,
    ADD CONSTRAINT chk_kurye_kapasite CHECK (gunluk_kapasite > 0),
    ADD CONSTRAINT chk_kurye_yuk CHECK (mevcut_yuk >= 0 AND mevcut_yuk <= gunluk_kapasite),
    ADD CONSTRAINT chk_kurye_performans CHECK (performans_puani BETWEEN 0 AND 100);

-- ---- ADRES KISITLARI ----
ALTER TABLE adres
    ADD CONSTRAINT fk_adres_kullanici FOREIGN KEY (kullanici_id) REFERENCES kullanici(kullanici_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_adres_bolge FOREIGN KEY (bolge_id) REFERENCES bolge(bolge_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_adres_posta_kodu CHECK (posta_kodu ~ '^[0-9]{5}$');

-- ---- DOLAP KISITLARI ----
ALTER TABLE dolap
    ADD CONSTRAINT uq_dolap_adi UNIQUE (dolap_adi),
    ADD CONSTRAINT fk_dolap_bolge FOREIGN KEY (bolge_id) REFERENCES bolge(bolge_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_dolap_sube FOREIGN KEY (sube_id) REFERENCES sube(sube_id) ON DELETE RESTRICT;

-- ---- DOLAP GÖZ KAPASİTE KISITLARI ----
ALTER TABLE dolap_goz_kapasite
    ADD CONSTRAINT fk_dgk_dolap FOREIGN KEY (dolap_id) REFERENCES dolap(dolap_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_dgk_boyut CHECK (goz_boyutu IN ('KUCUK', 'ORTA', 'BUYUK')),
    ADD CONSTRAINT chk_dgk_toplam CHECK (toplam_goz >= 0),
    ADD CONSTRAINT chk_dgk_bos CHECK (bos_goz BETWEEN 0 AND toplam_goz),
    ADD CONSTRAINT chk_dgk_olculer CHECK (maks_en_cm > 0 AND maks_boy_cm > 0 AND maks_yukseklik_cm > 0);

-- ---- DOLAP FİZİKSEL GÖZ KISITLARI ----
ALTER TABLE dolap_goz
    ADD CONSTRAINT uq_dolap_goz_kod UNIQUE (dolap_id, goz_kodu),
    ADD CONSTRAINT fk_dolap_goz_kapasite FOREIGN KEY (dolap_id, goz_boyutu)
        REFERENCES dolap_goz_kapasite(dolap_id, goz_boyutu) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_dolap_goz_durum CHECK (durum IN ('BOS', 'REZERVE', 'DOLU', 'PASIF'));

-- ---- TARİFE KISITLARI ----
ALTER TABLE tarife
    ADD CONSTRAINT uq_tarife_adi UNIQUE (tarife_adi),
    ADD CONSTRAINT chk_tarife_desi CHECK (min_desi >= 0 AND max_desi > min_desi),
    ADD CONSTRAINT chk_tarife_ucret CHECK (birim_fiyat >= 0 AND km_katsayi >= 0);

-- ---- GÖNDERİ KISITLARI ----
ALTER TABLE gonderi
    ADD CONSTRAINT uq_gonderi_takip_no UNIQUE (takip_no),
    ADD CONSTRAINT fk_gonderi_gonderen FOREIGN KEY (gonderen_id) REFERENCES kullanici(kullanici_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_gonderi_alici_adres FOREIGN KEY (alici_adres_id) REFERENCES adres(adres_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_gonderi_cikis_sube FOREIGN KEY (cikis_sube_id) REFERENCES sube(sube_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_gonderi_varis_sube FOREIGN KEY (varis_sube_id) REFERENCES sube(sube_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_gonderi_kurye FOREIGN KEY (kurye_id) REFERENCES kurye(kurye_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_gonderi_dolap FOREIGN KEY (dolap_id) REFERENCES dolap(dolap_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_gonderi_alici_ad CHECK (alici_ad !~ '[0-9]'),
    ADD CONSTRAINT chk_gonderi_alici_telefon CHECK (alici_telefon ~ '^5[0-9]{2}-[0-9]{3}-[0-9]{4}$'),
    ADD CONSTRAINT chk_gonderi_olcu CHECK (en_cm > 0 AND boy_cm > 0 AND yukseklik_cm > 0),
    ADD CONSTRAINT chk_gonderi_agirlik CHECK (gercek_agirlik_kg > 0 AND desi > 0),
    ADD CONSTRAINT chk_gonderi_ucret_mesafe CHECK (ucret >= 0 AND mesafe_km > 0),
    ADD CONSTRAINT chk_gonderi_sube_farkli CHECK (cikis_sube_id <> varis_sube_id),
    ADD CONSTRAINT chk_gonderi_oncelik CHECK (oncelik IN ('STANDART', 'HIZLI')),
    ADD CONSTRAINT chk_gonderi_durum CHECK (durum IN (
        'HAZIRLANDI', 'SUBEDE', 'YOLDA', 'DAGITIMDA', 'TESLIM_EDILDI', 'IPTAL', 'HASARLI', 'IADE'
    )),
    ADD CONSTRAINT chk_gonderi_teslim_tipi CHECK (teslim_tipi IN ('ADRES', 'DOLAP', 'SUBE')),
    ADD CONSTRAINT chk_gonderi_dolap_tutarlilik CHECK (
        (teslim_tipi = 'DOLAP' AND dolap_id IS NOT NULL)
        OR (teslim_tipi <> 'DOLAP' AND dolap_id IS NULL)
    );

-- ---- GÖNDERİ HAREKET KISITLARI ----
ALTER TABLE gonderi_hareket
    ADD CONSTRAINT fk_hareket_gonderi FOREIGN KEY (gonderi_id) REFERENCES gonderi(gonderi_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_hareket_sube FOREIGN KEY (sube_id) REFERENCES sube(sube_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_hareket_yeni_durum CHECK (yeni_durum IN (
        'HAZIRLANDI', 'SUBEDE', 'YOLDA', 'DAGITIMDA', 'TESLIM_EDILDI', 'IPTAL', 'HASARLI', 'IADE'
    ));

-- ---- FATURA KISITLARI ----
ALTER TABLE fatura
    ADD CONSTRAINT uq_fatura_gonderi UNIQUE (gonderi_id),
    ADD CONSTRAINT fk_fatura_gonderi FOREIGN KEY (gonderi_id) REFERENCES gonderi(gonderi_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_fatura_agirlik_tipi CHECK (kullanilan_agirlik_tipi IN ('DESI', 'GERCEK')),
    ADD CONSTRAINT chk_fatura_tutarlar CHECK (
        hesaplanan_desi > 0 AND mesafe_km > 0
        AND ara_tutar >= 0 AND indirim_tutari >= 0
        AND sigorta_bedeli >= 0 AND toplam_tutar >= 0
    );

-- ---- KUPON KISITLARI ----
ALTER TABLE kupon
    ADD CONSTRAINT uq_kupon_kod UNIQUE (kod),
    ADD CONSTRAINT uq_kupon_kaynak_gonderi UNIQUE (kaynak_gonderi_id),
    ADD CONSTRAINT fk_kupon_kullanici FOREIGN KEY (kullanici_id) REFERENCES kullanici(kullanici_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_kupon_kaynak_gonderi FOREIGN KEY (kaynak_gonderi_id) REFERENCES gonderi(gonderi_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_kupon_kullanilan_gonderi FOREIGN KEY (kullanilan_gonderi_id) REFERENCES gonderi(gonderi_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_kupon_oran CHECK (indirim_orani > 0 AND indirim_orani <= 100);

-- ---- GECİKME LOG KISITLARI ----
ALTER TABLE gecikme_log
    ADD CONSTRAINT uq_gecikme_gonderi UNIQUE (gonderi_id),
    ADD CONSTRAINT fk_gecikme_gonderi FOREIGN KEY (gonderi_id) REFERENCES gonderi(gonderi_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_gecikme_kurye FOREIGN KEY (kurye_id) REFERENCES kurye(kurye_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_gecikme_sube FOREIGN KEY (sube_id) REFERENCES sube(sube_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_gecikme_saat CHECK (gecikme_saat > 0);

-- ---- DOLAP TESLİM KISITLARI ----
ALTER TABLE dolap_teslim
    ADD CONSTRAINT uq_dolap_teslim_gonderi UNIQUE (gonderi_id),
    ADD CONSTRAINT fk_dt_gonderi FOREIGN KEY (gonderi_id) REFERENCES gonderi(gonderi_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_dt_dolap FOREIGN KEY (dolap_id) REFERENCES dolap(dolap_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_dt_goz FOREIGN KEY (goz_id) REFERENCES dolap_goz(goz_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_dt_kapasite FOREIGN KEY (dolap_id, goz_boyutu)
        REFERENCES dolap_goz_kapasite(dolap_id, goz_boyutu) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_dt_boyut CHECK (goz_boyutu IN ('KUCUK', 'ORTA', 'BUYUK')),
    ADD CONSTRAINT chk_dt_durum CHECK (durum IN (
        'REZERVE', 'YERLESTIRILDI', 'TESLIM_ALINDI', 'SURESI_DOLDU', 'IPTAL', 'IADE_BOSALTILDI'
    )),
    ADD CONSTRAINT chk_dt_deneme CHECK (hatali_deneme_sayisi >= 0);

-- ---- SİGORTA KISITLARI ----
ALTER TABLE sigorta
    ADD CONSTRAINT uq_sigorta_gonderi UNIQUE (gonderi_id),
    ADD CONSTRAINT fk_sigorta_gonderi FOREIGN KEY (gonderi_id) REFERENCES gonderi(gonderi_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_sigorta_tutar CHECK (beyan_edilen_deger > 0 AND sigorta_bedeli >= 0);

-- ---- TAZMİNAT TALEBİ KISITLARI ----
ALTER TABLE tazminat_talebi
    ADD CONSTRAINT uq_tazminat_gonderi UNIQUE (gonderi_id),
    ADD CONSTRAINT uq_tazminat_sigorta UNIQUE (sigorta_id),
    ADD CONSTRAINT fk_tazminat_gonderi FOREIGN KEY (gonderi_id) REFERENCES gonderi(gonderi_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_tazminat_sigorta FOREIGN KEY (sigorta_id) REFERENCES sigorta(sigorta_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_tazminat_durum CHECK (durum IN ('BEKLEMEDE', 'ONAYLANDI', 'REDDEDILDI')),
    ADD CONSTRAINT chk_tazminat_tutar CHECK (talep_tutari > 0);

-- ---- DEĞERLENDİRME KISITLARI ----
ALTER TABLE degerlendirme
    ADD CONSTRAINT uq_degerlendirme_gonderi UNIQUE (gonderi_id),
    ADD CONSTRAINT fk_degerlendirme_gonderi FOREIGN KEY (gonderi_id) REFERENCES gonderi(gonderi_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_degerlendirme_kurye FOREIGN KEY (kurye_id) REFERENCES kurye(kurye_id) ON DELETE RESTRICT,
    ADD CONSTRAINT fk_degerlendirme_musteri FOREIGN KEY (musteri_id) REFERENCES kullanici(kullanici_id) ON DELETE RESTRICT,
    ADD CONSTRAINT chk_degerlendirme_puan CHECK (puan BETWEEN 1 AND 5),
    ADD CONSTRAINT chk_degerlendirme_hiz CHECK (hiz_puani BETWEEN 1 AND 5),
    ADD CONSTRAINT chk_degerlendirme_paket CHECK (paket_durum_puani BETWEEN 1 AND 5),
    ADD CONSTRAINT chk_degerlendirme_iletisim CHECK (iletisim_puani BETWEEN 1 AND 5);

-- ---- İŞLEM LOG KISITLARI ----
ALTER TABLE islem_log
    ADD CONSTRAINT chk_islem_log_tip CHECK (islem_tipi IN ('INSERT', 'UPDATE', 'DELETE'));
