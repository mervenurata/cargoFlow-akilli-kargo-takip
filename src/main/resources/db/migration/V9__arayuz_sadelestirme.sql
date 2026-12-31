-- V8 üzerindeki mevcut kurulumlar için. Önce yedek alın.
-- Flyway değişiklikleri tek işlemde uygular. Harici bağımlılıklar varsa CASCADE kullanılmaz.
DROP VIEW v_geciken_gonderiler;
DROP VIEW v_gonderi_takip;
DROP PROCEDURE sp_kurye_performans(bigint);

CREATE OR REPLACE PROCEDURE sp_dolaptan_teslim_al(
    IN p_gonderi_id BIGINT,
    IN p_pin        VARCHAR
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_dt RECORD;
    v_varis_sube BIGINT;
    v_gonderi_durum VARCHAR(20);
BEGIN
    IF p_pin IS NULL OR p_pin !~ '^[0-9]{6}$' THEN
        RAISE EXCEPTION 'PIN_FORMAT_HATASI: Lütfen 6 haneli sayısal teslim alma PIN kodunu giriniz.';
    END IF;

    SELECT dt.teslim_id, dt.dolap_id, dt.goz_boyutu, dt.durum, dt.pin_kodu,
           dt.pin_son_kullanma, dt.alindi_mi, dt.hatali_deneme_sayisi,
           g.varis_sube_id, g.durum AS gonderi_durum
      INTO v_dt
      FROM dolap_teslim dt
      JOIN gonderi g ON g.gonderi_id = dt.gonderi_id
     WHERE dt.gonderi_id = p_gonderi_id
       FOR UPDATE OF dt, g;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'DOLAP_KAYDI_YOK: Bu gönderi için akıllı kargo dolabı teslimat kaydı bulunamadı.';
    END IF;

    IF v_dt.alindi_mi OR v_dt.durum = 'TESLIM_ALINDI' THEN
        RAISE EXCEPTION 'PIN_KULLANILMIS: Bu teslim alma PIN kodu daha önce kullanılmıştır.';
    END IF;

    IF v_dt.durum = 'REZERVE' THEN
        RAISE EXCEPTION 'PAKET_DOLAPTA_DEGIL: Gönderiniz henüz akıllı kargo dolabına yerleştirilmemiştir.';
    END IF;

    IF v_dt.durum IN ('IPTAL', 'IADE_BOSALTILDI') THEN
        RAISE EXCEPTION 'DOLAP_ISLEM_KAPALI: Bu dolap teslimatı iptal veya iade nedeniyle kapatılmıştır.';
    END IF;

    IF v_dt.hatali_deneme_sayisi >= 5 THEN
        RAISE EXCEPTION 'PIN_DENEME_ASIMI: Maksimum hatalı PIN deneme sayısına ulaşıldı. Lütfen yeni PIN oluşturunuz.';
    END IF;

    IF v_dt.durum = 'SURESI_DOLDU' OR v_dt.pin_son_kullanma < CURRENT_TIMESTAMP THEN
        RAISE EXCEPTION 'PIN_SURESI_DOLDU: Teslim alma PIN kodunun geçerlilik süresi dolmuştur. Lütfen yeni PIN oluşturunuz.';
    END IF;

    IF v_dt.pin_kodu <> crypt(p_pin, v_dt.pin_kodu) THEN
        RAISE EXCEPTION 'PIN_HATALI: Girilen teslim alma PIN kodu hatalıdır.';
    END IF;

    IF v_dt.gonderi_durum <> 'DAGITIMDA' THEN
        RAISE EXCEPTION 'DURUM_UYUMSUZ: Gönderi dolaptan teslim alınabilmesi için dağıtımda olmalıdır.';
    END IF;

    -- Dolap teslimini tamamla (trg_dolap_goz_serbest göz kapasitesini serbest bırakır)
    UPDATE dolap_teslim
       SET alindi_mi = TRUE,
           durum = 'TESLIM_ALINDI'
     WHERE teslim_id = v_dt.teslim_id;

    -- Gönderiyi TESLIM_EDILDI durumuna çek
    PERFORM set_config('app.hareket_aciklama', 'Akıllı kargo dolabından PIN doğrulaması ile teslim alındı.', TRUE);
    PERFORM set_config('app.hareket_sube_id', v_dt.varis_sube_id::TEXT, TRUE);

    UPDATE gonderi
       SET durum = 'TESLIM_EDILDI'
     WHERE gonderi_id = p_gonderi_id;
END;
$$;

CREATE OR REPLACE FUNCTION fn_trg_hareket_yaz()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_aciklama VARCHAR(300);
    v_sube_txt TEXT;
    v_sube_id  BIGINT;
BEGIN
    IF TG_OP = 'UPDATE' AND NEW.durum IS NOT DISTINCT FROM OLD.durum THEN
        RETURN NEW;
    END IF;

    v_aciklama := NULLIF(current_setting('app.hareket_aciklama', TRUE), '');
    v_sube_txt := NULLIF(current_setting('app.hareket_sube_id', TRUE), '');

    IF v_sube_txt IS NOT NULL AND v_sube_txt ~ '^[0-9]+$' THEN
        v_sube_id := v_sube_txt::BIGINT;
    ELSE
        v_sube_id := CASE
            WHEN NEW.durum IN ('HAZIRLANDI', 'SUBEDE', 'IPTAL') THEN NEW.cikis_sube_id
            ELSE NEW.varis_sube_id
        END;
    END IF;

    IF v_aciklama IS NULL THEN
        v_aciklama := CASE NEW.durum
            WHEN 'HAZIRLANDI'    THEN 'Gönderi kaydı oluşturuldu.'
            WHEN 'SUBEDE'        THEN 'Gönderi çıkış şubesine kabul edildi.'
            WHEN 'YOLDA'         THEN 'Gönderi transfer aracına yüklendi ve yola çıktı.'
            WHEN 'DAGITIMDA'     THEN 'Gönderi kurye tarafından dağıtıma çıkarıldı.'
            WHEN 'TESLIM_EDILDI' THEN 'Gönderi alıcıya başarıyla teslim edildi.'
            WHEN 'IPTAL'         THEN 'Gönderi iptal edildi.'
            WHEN 'HASARLI'       THEN 'Gönderi hasarlı olarak bildirildi.'
            WHEN 'IADE'          THEN 'Gönderi iade sürecine alındı.'
            ELSE 'Gönderi durumu güncellendi.'
        END;
    END IF;

    INSERT INTO gonderi_hareket (gonderi_id, yeni_durum, sube_id, aciklama)
    VALUES (
        NEW.gonderi_id,
        NEW.durum,
        v_sube_id,
        v_aciklama
    );

    -- Bir sonraki ifadeyi etkilememesi için oturum açıklamasını temizle
    PERFORM set_config('app.hareket_aciklama', '', TRUE);
    PERFORM set_config('app.hareket_sube_id', '', TRUE);

    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION fn_trg_sla_kontrol()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_kupon_kodu   VARCHAR(30);
    v_eklendi      BOOLEAN := FALSE;
BEGIN
    IF NEW.durum = 'TESLIM_EDILDI' AND OLD.durum IS DISTINCT FROM 'TESLIM_EDILDI' THEN
        IF NEW.teslim_tarihi > NEW.tahmini_teslim_tarihi THEN

            -- Mükerrer gecikme kaydını önle
            INSERT INTO gecikme_log (gonderi_id) VALUES (NEW.gonderi_id)
            ON CONFLICT (gonderi_id) DO NOTHING;

            GET DIAGNOSTICS v_eklendi = ROW_COUNT;

            IF v_eklendi THEN
                -- Kurye ve şube performans puanı güncellemesi
                IF NEW.kurye_id IS NOT NULL THEN
                    UPDATE kurye
                       SET performans_puani = GREATEST(0.00, performans_puani - 3.00)
                     WHERE kurye_id = NEW.kurye_id;
                END IF;

                UPDATE sube
                   SET performans_puani = GREATEST(0.00, performans_puani - 2.00)
                 WHERE sube_id = NEW.varis_sube_id;

                -- Müşteriye otomatik %15 indirim kuponu (aynı gönderi için tek kupon garantisi)
                v_kupon_kodu := 'GCK15-' || UPPER(SUBSTRING(ENCODE(gen_random_bytes(3), 'hex') FROM 1 FOR 6));

                INSERT INTO kupon (
                    kullanici_id, kaynak_gonderi_id, kod, indirim_orani,
                    kullanildi_mi, son_kullanma, olusturma_nedeni
                ) VALUES (
                    NEW.gonderen_id,
                    NEW.gonderi_id,
                    v_kupon_kodu,
                    15.00,
                    FALSE,
                    CURRENT_TIMESTAMP + INTERVAL '60 days',
                    FORMAT('Önceki gönderinizde (%s) yaşanan gecikme nedeniyle %%15 indirim kuponunuz bulunmaktadır.', NEW.takip_no)
                )
                ON CONFLICT (kaynak_gonderi_id) DO NOTHING;
            END IF;
        ELSE
            -- Zamanında teslimat ödülü
            IF NEW.kurye_id IS NOT NULL THEN
                UPDATE kurye
                   SET performans_puani = LEAST(100.00, performans_puani + 0.50)
                 WHERE kurye_id = NEW.kurye_id;
            END IF;

            UPDATE sube
               SET performans_puani = LEAST(100.00, performans_puani + 0.25)
             WHERE sube_id = NEW.varis_sube_id;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

CREATE OR REPLACE FUNCTION fn_trg_audit_log()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_aktor     VARCHAR(120);
    v_ozet      VARCHAR(300);
BEGIN
    v_aktor := COALESCE(NULLIF(current_setting('app.current_user', TRUE), ''), CURRENT_USER);

    IF TG_TABLE_NAME = 'gonderi' THEN
        v_ozet := CASE TG_OP
            WHEN 'INSERT' THEN FORMAT('%s numaralı yeni gönderi oluşturuldu.', NEW.takip_no)
            WHEN 'UPDATE' THEN
                CASE
                    WHEN OLD.durum IS DISTINCT FROM NEW.durum THEN
                        FORMAT('%s numaralı gönderinin durumu %s -> %s olarak güncellendi.', NEW.takip_no, OLD.durum, NEW.durum)
                    WHEN OLD.kurye_id IS DISTINCT FROM NEW.kurye_id THEN
                        FORMAT('%s numaralı gönderinin kurye ataması güncellendi.', NEW.takip_no)
                    ELSE FORMAT('%s numaralı gönderi bilgileri güncellendi.', NEW.takip_no)
                END
            ELSE FORMAT('%s numaralı gönderi kaydı silindi.', OLD.takip_no)
        END;

    ELSIF TG_TABLE_NAME = 'kurye' THEN
        v_ozet := CASE TG_OP
            WHEN 'INSERT' THEN FORMAT('Yeni kurye kaydı eklendi (#%s).', NEW.kurye_id)
            WHEN 'UPDATE' THEN FORMAT('Kurye kaydı güncellendi (#%s, yük: %s/%s, puan: %s).',
                                      NEW.kurye_id, NEW.mevcut_yuk, NEW.gunluk_kapasite, NEW.performans_puani)
            ELSE FORMAT('Kurye kaydı silindi (#%s).', OLD.kurye_id)
        END;

    ELSIF TG_TABLE_NAME = 'sube' THEN
        v_ozet := CASE TG_OP
            WHEN 'INSERT' THEN FORMAT('%s şubesi sisteme eklendi.', NEW.sube_adi)
            WHEN 'UPDATE' THEN FORMAT('%s şube bilgileri güncellendi (puan: %s).', NEW.sube_adi, NEW.performans_puani)
            ELSE FORMAT('%s şubesi silindi.', OLD.sube_adi)
        END;
    END IF;

    INSERT INTO islem_log (tablo_adi, islem_tipi, ozet_aciklama, kullanici)
    VALUES (TG_TABLE_NAME, TG_OP, v_ozet, v_aktor);

    RETURN COALESCE(NEW, OLD);
END;
$$;

ALTER TABLE gonderi_hareket DROP COLUMN eski_durum;
ALTER TABLE dolap_teslim DROP COLUMN teslim_alma_zamani;
ALTER TABLE gecikme_log DROP COLUMN kurye_id, DROP COLUMN sube_id,
    DROP COLUMN gecikme_saat, DROP COLUMN kayit_zamani;
ALTER TABLE islem_log DROP COLUMN kayit_id, DROP COLUMN eski_deger, DROP COLUMN yeni_deger;
