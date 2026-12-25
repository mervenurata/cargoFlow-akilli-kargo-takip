-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 01_tables.sql : Temel İlişkisel Tablo Tanımları (20 Temel + 1 Yardımcı Tablo)
-- ============================================================================

-- Kriptografik PIN ve parola hash işlemleri için pgcrypto eklentisi
CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. KULLANICI TABLOSU (Müşteri, Kurye ve Yönetici hesapları)
CREATE TABLE kullanici (
    kullanici_id      BIGSERIAL     PRIMARY KEY,
    ad                VARCHAR(60)   NOT NULL,
    soyad             VARCHAR(60)   NOT NULL,
    email             VARCHAR(120)  NOT NULL,
    sifre_hash        VARCHAR(255)  NOT NULL,
    telefon           VARCHAR(15)   NOT NULL,
    rol               VARCHAR(20)   NOT NULL DEFAULT 'MUSTERI',
    aktif             BOOLEAN       NOT NULL DEFAULT TRUE,
    olusturma_tarihi  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. BÖLGE TABLOSU (İl / İlçe / Dağıtım Bölgesi hiyerarşisi)
CREATE TABLE bolge (
    bolge_id          BIGSERIAL     PRIMARY KEY,
    bolge_adi         VARCHAR(100)  NOT NULL,
    il                VARCHAR(60)   NOT NULL,
    ilce              VARCHAR(60)   NOT NULL
);

-- 3. ŞUBE TABLOSU
CREATE TABLE sube (
    sube_id           BIGSERIAL     PRIMARY KEY,
    sube_adi          VARCHAR(120)  NOT NULL,
    adres             VARCHAR(300)  NOT NULL,
    telefon           VARCHAR(15)   NOT NULL,
    bolge_id          BIGINT        NOT NULL,
    performans_puani  NUMERIC(5,2)  NOT NULL DEFAULT 100.00,
    aktif             BOOLEAN       NOT NULL DEFAULT TRUE
);

-- 4. ŞUBELER ARASI MESAFE TABLOSU (Bileşik Birincil Anahtar)
CREATE TABLE sube_mesafe (
    sube_a_id         BIGINT        NOT NULL,
    sube_b_id         BIGINT        NOT NULL,
    mesafe_km         NUMERIC(8,2)  NOT NULL,
    PRIMARY KEY (sube_a_id, sube_b_id)
);

-- 5. ARAÇ TABLOSU
CREATE TABLE arac (
    arac_id           BIGSERIAL     PRIMARY KEY,
    plaka             VARCHAR(15)   NOT NULL,
    tip               VARCHAR(40)   NOT NULL,
    kapasite_desi     NUMERIC(10,2) NOT NULL,
    sube_id           BIGINT        NOT NULL,
    aktif             BOOLEAN       NOT NULL DEFAULT TRUE
);

-- 6. KURYE TABLOSU
CREATE TABLE kurye (
    kurye_id          BIGSERIAL     PRIMARY KEY,
    kullanici_id      BIGINT        NOT NULL,
    sube_id           BIGINT        NOT NULL,
    bolge_id          BIGINT        NOT NULL,
    arac_id           BIGINT,
    gunluk_kapasite   INTEGER       NOT NULL,
    mevcut_yuk        INTEGER       NOT NULL DEFAULT 0,
    performans_puani  NUMERIC(5,2)  NOT NULL DEFAULT 100.00,
    aktif             BOOLEAN       NOT NULL DEFAULT TRUE
);

-- 7. ADRES TABLOSU
CREATE TABLE adres (
    adres_id          BIGSERIAL     PRIMARY KEY,
    kullanici_id      BIGINT        NOT NULL,
    baslik            VARCHAR(80)   NOT NULL,
    mahalle           VARCHAR(100)  NOT NULL DEFAULT '',
    acik_adres        VARCHAR(300)  NOT NULL,
    posta_kodu        VARCHAR(5)    NOT NULL,
    bolge_id          BIGINT        NOT NULL
);

-- 8. AKILLI KARGO DOLABI TABLOSU
CREATE TABLE dolap (
    dolap_id          BIGSERIAL     PRIMARY KEY,
    dolap_adi         VARCHAR(120)  NOT NULL,
    konum_aciklama    VARCHAR(250)  NOT NULL,
    bolge_id          BIGINT        NOT NULL,
    sube_id           BIGINT        NOT NULL,
    aktif             BOOLEAN       NOT NULL DEFAULT TRUE
);

-- 9. DOLAP GÖZ KAPASİTE TABLOSU (Bileşik Birincil Anahtar)
CREATE TABLE dolap_goz_kapasite (
    dolap_id          BIGINT        NOT NULL,
    goz_boyutu        VARCHAR(10)   NOT NULL,
    toplam_goz        INTEGER       NOT NULL,
    bos_goz           INTEGER       NOT NULL,
    maks_en_cm        NUMERIC(6,2)  NOT NULL DEFAULT 40.00,
    maks_boy_cm       NUMERIC(6,2)  NOT NULL DEFAULT 50.00,
    maks_yukseklik_cm NUMERIC(6,2)  NOT NULL DEFAULT 40.00,
    PRIMARY KEY (dolap_id, goz_boyutu)
);

-- 10. YARDIMCI TABLO: DOLAP FİZİKSEL GÖZLERİ
-- Görsel kargo dolabı ekranında her bir fiziksel bölmenin durumunu
-- (BOS, REZERVE, DOLU, PASIF) dolap_goz_kapasite sayacıyla tutarlı izler.
CREATE TABLE dolap_goz (
    goz_id            BIGSERIAL     PRIMARY KEY,
    dolap_id          BIGINT        NOT NULL,
    goz_kodu          VARCHAR(10)   NOT NULL,
    goz_boyutu        VARCHAR(10)   NOT NULL,
    durum             VARCHAR(15)   NOT NULL DEFAULT 'BOS'
);

-- 11. FİYAT TARİFE TABLOSU
CREATE TABLE tarife (
    tarife_id         BIGSERIAL     PRIMARY KEY,
    tarife_adi        VARCHAR(80)   NOT NULL,
    min_desi          NUMERIC(8,2)  NOT NULL,
    max_desi          NUMERIC(8,2)  NOT NULL,
    birim_fiyat       NUMERIC(10,2) NOT NULL,
    km_katsayi        NUMERIC(8,4)  NOT NULL,
    aktif             BOOLEAN       NOT NULL DEFAULT TRUE
);

-- 12. GÖNDERİ TABLOSU
CREATE TABLE gonderi (
    gonderi_id            BIGSERIAL     PRIMARY KEY,
    takip_no              VARCHAR(30)   NOT NULL,
    gonderen_id           BIGINT        NOT NULL,
    alici_ad              VARCHAR(120)  NOT NULL,
    alici_telefon         VARCHAR(15)   NOT NULL,
    alici_email           VARCHAR(120),
    alici_adres_id        BIGINT,
    cikis_sube_id         BIGINT        NOT NULL,
    varis_sube_id         BIGINT        NOT NULL,
    kurye_id              BIGINT,
    en_cm                 NUMERIC(8,2)  NOT NULL,
    boy_cm                NUMERIC(8,2)  NOT NULL,
    yukseklik_cm          NUMERIC(8,2)  NOT NULL,
    gercek_agirlik_kg     NUMERIC(8,2)  NOT NULL,
    desi                  NUMERIC(10,2) NOT NULL,
    icerik_aciklama       VARCHAR(250)  NOT NULL,
    teslimat_notu         VARCHAR(300),
    oncelik               VARCHAR(15)   NOT NULL DEFAULT 'STANDART',
    ucret                 NUMERIC(10,2) NOT NULL,
    mesafe_km             NUMERIC(8,2)  NOT NULL,
    tahmini_teslim_tarihi TIMESTAMP     NOT NULL,
    durum                 VARCHAR(20)   NOT NULL DEFAULT 'HAZIRLANDI',
    teslim_tipi           VARCHAR(15)   NOT NULL,
    dolap_id              BIGINT,
    atama_aciklama        VARCHAR(300),
    olusturma_tarihi      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    teslim_tarihi         TIMESTAMP
);

-- 13. GÖNDERİ HAREKET GEÇMİŞİ TABLOSU
CREATE TABLE gonderi_hareket (
    hareket_id        BIGSERIAL     PRIMARY KEY,
    gonderi_id        BIGINT        NOT NULL,
    eski_durum        VARCHAR(20),
    yeni_durum        VARCHAR(20)   NOT NULL,
    sube_id           BIGINT,
    aciklama          VARCHAR(300),
    islem_zamani      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 14. FATURA TABLOSU (Gönderi ile 1:1)
CREATE TABLE fatura (
    fatura_id              BIGSERIAL     PRIMARY KEY,
    gonderi_id             BIGINT        NOT NULL,
    hesaplanan_desi        NUMERIC(10,2) NOT NULL,
    kullanilan_agirlik_tipi VARCHAR(15)  NOT NULL,
    mesafe_km              NUMERIC(8,2)  NOT NULL,
    ara_tutar              NUMERIC(10,2) NOT NULL,
    indirim_tutari         NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    sigorta_bedeli         NUMERIC(10,2) NOT NULL DEFAULT 0.00,
    toplam_tutar           NUMERIC(10,2) NOT NULL,
    kesim_tarihi           TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 15. İNDİRİM KUPONU TABLOSU
CREATE TABLE kupon (
    kupon_id             BIGSERIAL     PRIMARY KEY,
    kullanici_id         BIGINT        NOT NULL,
    kaynak_gonderi_id    BIGINT,
    kullanilan_gonderi_id BIGINT,
    kod                  VARCHAR(30)   NOT NULL,
    indirim_orani        NUMERIC(5,2)  NOT NULL,
    kullanildi_mi        BOOLEAN       NOT NULL DEFAULT FALSE,
    son_kullanma         TIMESTAMP     NOT NULL,
    olusturma_nedeni     VARCHAR(250)  NOT NULL,
    olusturma_tarihi     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 16. GECİKME (SLA) KAYIT TABLOSU
CREATE TABLE gecikme_log (
    log_id            BIGSERIAL     PRIMARY KEY,
    gonderi_id        BIGINT        NOT NULL,
    kurye_id          BIGINT,
    sube_id           BIGINT        NOT NULL,
    gecikme_saat      NUMERIC(8,2)  NOT NULL,
    kayit_zamani      TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 17. DOLAP TESLİMAT TABLOSU (Gönderi ile 1:1)
CREATE TABLE dolap_teslim (
    teslim_id            BIGSERIAL     PRIMARY KEY,
    gonderi_id           BIGINT        NOT NULL,
    dolap_id             BIGINT        NOT NULL,
    goz_id               BIGINT,
    goz_boyutu           VARCHAR(10)   NOT NULL,
    durum                VARCHAR(20)   NOT NULL DEFAULT 'REZERVE',
    pin_kodu             VARCHAR(255)  NOT NULL,
    pin_son_kullanma     TIMESTAMP     NOT NULL,
    hatali_deneme_sayisi INTEGER       NOT NULL DEFAULT 0,
    alindi_mi            BOOLEAN       NOT NULL DEFAULT FALSE,
    goz_serbest_mi       BOOLEAN       NOT NULL DEFAULT FALSE,
    yerlestirme_zamani   TIMESTAMP,
    teslim_alma_zamani   TIMESTAMP,
    olusturma_zamani     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 18. KARGO SİGORTA TABLOSU (Gönderi ile 1:1)
CREATE TABLE sigorta (
    sigorta_id         BIGSERIAL     PRIMARY KEY,
    gonderi_id         BIGINT        NOT NULL,
    beyan_edilen_deger NUMERIC(12,2) NOT NULL,
    sigorta_bedeli     NUMERIC(10,2) NOT NULL,
    kapsam_baslangic   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 19. TAZMİNAT TALEBİ TABLOSU
CREATE TABLE tazminat_talebi (
    talep_id          BIGSERIAL     PRIMARY KEY,
    gonderi_id        BIGINT        NOT NULL,
    sigorta_id        BIGINT        NOT NULL,
    talep_tutari      NUMERIC(12,2) NOT NULL,
    durum             VARCHAR(20)   NOT NULL DEFAULT 'BEKLEMEDE',
    olusturma_zamani  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    karar_zamani      TIMESTAMP,
    aciklama          VARCHAR(400)
);

-- 20. KURYE DEĞERLENDİRME TABLOSU (Gönderi ile 1:1)
CREATE TABLE degerlendirme (
    degerlendirme_id  BIGSERIAL     PRIMARY KEY,
    gonderi_id        BIGINT        NOT NULL,
    kurye_id          BIGINT        NOT NULL,
    musteri_id        BIGINT        NOT NULL,
    puan              INTEGER       NOT NULL,
    hiz_puani         INTEGER       NOT NULL DEFAULT 5,
    paket_durum_puani INTEGER       NOT NULL DEFAULT 5,
    iletisim_puani    INTEGER       NOT NULL DEFAULT 5,
    yorum             VARCHAR(500),
    tarih             TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 21. İŞLEM GEÇMİŞİ (AUDIT LOG) TABLOSU
CREATE TABLE islem_log (
    log_id            BIGSERIAL     PRIMARY KEY,
    tablo_adi         VARCHAR(60)   NOT NULL,
    islem_tipi        VARCHAR(15)   NOT NULL,
    kayit_id          BIGINT        NOT NULL,
    eski_deger        JSONB,
    yeni_deger        JSONB,
    ozet_aciklama     VARCHAR(300),
    kullanici         VARCHAR(120)  NOT NULL DEFAULT CURRENT_USER,
    zaman             TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP
);
