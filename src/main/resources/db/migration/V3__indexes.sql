-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 03_indexes.sql : Performans ve Bütünlük İndeksleri
-- ============================================================================

-- Şube çiftleri arasında ters yönlü mükerrer mesafe kaydını önleyen benzersiz indeks
CREATE UNIQUE INDEX uq_sube_mesafe_cift
    ON sube_mesafe (LEAST(sube_a_id, sube_b_id), GREATEST(sube_a_id, sube_b_id));

-- Gönderi sorguları (takip no, durum, gönderen, kurye, şube, tarih, gecikme)
CREATE INDEX idx_gonderi_durum ON gonderi (durum);
CREATE INDEX idx_gonderi_gonderen ON gonderi (gonderen_id, olusturma_tarihi DESC);
CREATE INDEX idx_gonderi_kurye_durum ON gonderi (kurye_id, durum);
CREATE INDEX idx_gonderi_varis_sube ON gonderi (varis_sube_id, durum);
CREATE INDEX idx_gonderi_cikis_sube ON gonderi (cikis_sube_id);
CREATE INDEX idx_gonderi_tahmini_teslim ON gonderi (tahmini_teslim_tarihi)
    WHERE durum NOT IN ('TESLIM_EDILDI', 'IPTAL', 'IADE');
CREATE INDEX idx_gonderi_olusturma ON gonderi (olusturma_tarihi DESC);

-- Gönderi hareket zaman çizelgesi indeksleri
CREATE INDEX idx_hareket_gonderi_zaman ON gonderi_hareket (gonderi_id, islem_zamani ASC);

-- Kurye otomatik atama sorgusu için kısmi indeks (yalnızca aktif kuryeler)
CREATE INDEX idx_kurye_atama ON kurye (bolge_id, sube_id, mevcut_yuk, kurye_id)
    WHERE aktif = TRUE;

-- Müşteri kullanılabilir kupon sorgusu için kısmi indeks
CREATE INDEX idx_kupon_aktif_musteri ON kupon (kullanici_id, son_kullanma)
    WHERE kullanildi_mi = FALSE;

-- Dolap ve dolap teslim sorguları
CREATE INDEX idx_dolap_sube_bolge ON dolap (sube_id, bolge_id) WHERE aktif = TRUE;
CREATE INDEX idx_dolap_goz_durum ON dolap_goz (dolap_id, goz_boyutu, durum);
CREATE INDEX idx_dolap_teslim_durum_pin ON dolap_teslim (durum, pin_son_kullanma)
    WHERE alindi_mi = FALSE;

-- Raporlama ve analiz indeksleri
CREATE INDEX idx_fatura_kesim_tarihi ON fatura (kesim_tarihi DESC);
CREATE INDEX idx_gecikme_sube_kurye ON gecikme_log (sube_id, kurye_id, kayit_zamani DESC);
CREATE INDEX idx_tazminat_durum ON tazminat_talebi (durum, olusturma_zamani DESC);
CREATE INDEX idx_degerlendirme_kurye ON degerlendirme (kurye_id, tarih DESC);
CREATE INDEX idx_islem_log_zaman ON islem_log (zaman DESC);
CREATE INDEX idx_islem_log_tablo ON islem_log (tablo_adi, islem_tipi);
CREATE INDEX idx_adres_kullanici ON adres (kullanici_id);
CREATE INDEX idx_kullanici_rol ON kullanici (rol) WHERE aktif = TRUE;
