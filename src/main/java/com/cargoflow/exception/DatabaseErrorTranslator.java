package com.cargoflow.exception;

import java.sql.SQLException;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;

/**
 * Veri tabanı seviyesinden dönen tüm hata kodlarını son kullanıcıya yönelik
 * anlaşılır ve sade Türkçe ticari mesajlara dönüştürür.
 * Hiçbir teknik hata ayrıntısı arayüze sızdırılmaz.
 */
@Component
public class DatabaseErrorTranslator {

    public BusinessException translate(Throwable ex) {
        if (ex instanceof BusinessException be) {
            return be;
        }

        Throwable root = ex;
        while (root.getCause() != null && !(root instanceof SQLException)) {
            root = root.getCause();
        }

        String raw = root.getMessage() != null ? root.getMessage() : "";
        String sqlState = (root instanceof SQLException sqlEx) ? sqlEx.getSQLState() : null;

        // Özel iş kuralı hata ön ekleri
        if (raw.contains("KURYE_KAPASITE_DOLU")) {
            return new BusinessException("Seçilen kuryenin günlük teslimat kapasitesi dolmuştur. Lütfen başka bir kurye seçiniz.");
        }
        if (raw.contains("KURYE_PASIF")) {
            return new BusinessException("Pasif durumdaki bir kuryeye gönderi atanamaz.");
        }
        if (raw.contains("KURYE_ATANMAMIS")) {
            return new BusinessException("Kurye atanmamış bir gönderi dağıtıma çıkarılamaz.");
        }
        if (raw.contains("DOLAP_KAPASITE_DOLU")) {
            return new BusinessException("Seçtiğiniz kargo dolabında bu paket boyutu için yeterli boş alan bulunmamaktadır.");
        }
        if (raw.contains("DOLAP_OLCU_ASIMI") || raw.contains("DOLAP_BOYUT_ASIMI")) {
            return new BusinessException("Paketinizin ölçüleri veya hacmi seçilen akıllı kargo dolabı için uygun değildir.");
        }
        if (raw.contains("DOLAP_KONUM_UYUMSUZ")) {
            return new BusinessException("Seçtiğiniz kargo dolabı varış şubesinin hizmet bölgesinde değildir.");
        }
        if (raw.contains("DOLAP_PASIF")) {
            return new BusinessException("Seçtiğiniz akıllı kargo dolabı şu anda hizmet dışıdır.");
        }
        if (raw.contains("GECERSIZ_DURUM_GECISI")) {
            return new BusinessException("Bu gönderi mevcut durumundan seçtiğiniz aşamaya geçirilemez.");
        }
        if (raw.contains("IPTAL_GECERSIZ")) {
            return new BusinessException("Yalnızca hazırlanma aşamasındaki gönderiler iptal edilebilir.");
        }
        if (raw.contains("PIN_HATALI")) {
            return new BusinessException("Girdiğiniz 6 haneli teslim alma PIN kodu hatalıdır. Lütfen kontrol edip tekrar deneyiniz.");
        }
        if (raw.contains("PIN_FORMAT_HATASI")) {
            return new BusinessException("Lütfen 6 haneli sayısal teslim alma PIN kodunu giriniz.");
        }
        if (raw.contains("PIN_SURESI_DOLDU")) {
            return new BusinessException("Teslim alma PIN kodunuzun süresi dolmuştur. Yeni bir PIN kodu oluşturabilirsiniz.");
        }
        if (raw.contains("PIN_KULLANILMIS")) {
            return new BusinessException("Bu teslim alma PIN kodu daha önce kullanılmıştır.");
        }
        if (raw.contains("PIN_DENEME_ASIMI")) {
            return new BusinessException("Çok fazla hatalı PIN denemesi yapıldı. Güvenliğiniz için lütfen yeni PIN oluşturunuz.");
        }
        if (raw.contains("PAKET_DOLAPTA_DEGIL")) {
            return new BusinessException("Gönderiniz henüz akıllı kargo dolabına yerleştirilmemiştir.");
        }
        if (raw.contains("KUPON_KULLANILMIS")) {
            return new BusinessException("Seçtiğiniz indirim kuponu daha önce kullanılmıştır.");
        }
        if (raw.contains("KUPON_SURESI_DOLDU")) {
            return new BusinessException("Seçtiğiniz indirim kuponunun son kullanım tarihi geçmiştir.");
        }
        if (raw.contains("KUPON_GECERSIZ") || raw.contains("KUPON_YETKISIZ")) {
            return new BusinessException("Girilen indirim kuponu geçersiz veya hesabınıza tanımlı değildir.");
        }
        if (raw.contains("DEGERLENDIRME_DURUM_HATASI")) {
            return new BusinessException("Yalnızca teslim edilmiş gönderiler için kurye değerlendirmesi yapılabilir.");
        }
        if (raw.contains("DEGERLENDIRME_YETKISIZ")) {
            return new BusinessException("Yalnızca kendi gönderiniz için değerlendirme yapabilirsiniz.");
        }
        if (raw.contains("SIGORTA_ESIK_HATASI")) {
            return new BusinessException("Kargo sigortası 1.000 TL ve üzeri beyan edilen paket değerleri için düzenlenebilir.");
        }
        if (raw.contains("AYNI_SUBE_HATASI")) {
            return new BusinessException("Çıkış ve varış şubesi birbirinden farklı olmalıdır.");
        }
        if (raw.contains("MESAFE_BULUNAMADI")) {
            return new BusinessException("Seçilen çıkış ve varış şubeleri arasında rota mesafesi tanımlı değildir.");
        }
        if (raw.contains("TARIFE_BULUNAMADI")) {
            return new BusinessException("Girilen paket ağırlığı veya boyutu için uygun fiyat tarifesi bulunamadı.");
        }
        if (raw.contains("GECMIS_SILINEMEZ")) {
            return new BusinessException("Geçmiş işlem ve fatura kayıtları güvenlik ve muhasebe kuralları gereği silinemez.");
        }
        if (raw.contains("DOLAP_YERLESTIRME_HATASI")) {
            return new BusinessException("Paket yalnızca dağıtım aşamasındayken kargo dolabına yerleştirilebilir.");
        }

        // Standart PostgreSQL kısıt hata kodları
        if ("23505".equals(sqlState)) {
            if (raw.contains("email")) {
                return new BusinessException("Bu e-posta adresi ile kayıtlı bir hesap zaten bulunmaktadır.");
            }
            if (raw.contains("plaka")) {
                return new BusinessException("Bu araç plakası sistemde zaten kayıtlıdır.");
            }
            if (raw.contains("degerlendirme")) {
                return new BusinessException("Bu gönderi için daha önce değerlendirme yapılmış.");
            }
            if (raw.contains("sube_mesafe")) {
                return new BusinessException("Seçilen iki şube arasında zaten bir mesafe kaydı bulunmaktadır.");
            }
            if (raw.contains("sube_adi")) {
                return new BusinessException("Bu isimde bir şube zaten kayıtlıdır.");
            }
            if (raw.contains("dolap_adi")) {
                return new BusinessException("Bu isimde bir kargo dolabı zaten kayıtlıdır.");
            }
            if (raw.contains("kod")) {
                return new BusinessException("Bu kupon kodu sistemde zaten mevcuttur.");
            }
            return new BusinessException("Girdiğiniz bilgiler sistemde zaten kayıtlıdır.");
        }

        if ("23503".equals(sqlState)) {
            return new BusinessException("Bu kayıt aktif gönderiler veya diğer işlemlerle ilişkili olduğu için silinemiyor.");
        }

        if ("23514".equals(sqlState)) {
            if (raw.contains("telefon")) {
                return new BusinessException("Lütfen telefon numaranızı 532-123-4567 formatında giriniz.");
            }
            if (raw.contains("plaka")) {
                return new BusinessException("Lütfen geçerli bir Türkiye araç plakası giriniz (Örn: 06 CF 123).");
            }
            if (raw.contains("posta_kodu")) {
                return new BusinessException("Posta kodu 5 rakamdan oluşmalıdır (Örn: 06490).");
            }
            if (raw.contains("ad_rakam") || raw.contains("alici_ad")) {
                return new BusinessException("Ad ve soyad alanları rakam içeremez.");
            }
            if (raw.contains("olcu") || raw.contains("agirlik")) {
                return new BusinessException("Paket ölçüleri ve ağırlığı sıfırdan büyük olmalıdır.");
            }
            return new BusinessException("Girilen değerler sistem kurallarına uygun değildir. Lütfen form alanlarını kontrol ediniz.");
        }

        if ("08001".equals(sqlState) || "08006".equals(sqlState) || ex instanceof DataAccessException && raw.contains("Connection")) {
            return new BusinessException("Hizmet şu anda geçici olarak yanıt veremiyor. Lütfen kısa bir süre sonra tekrar deneyiniz.");
        }

        return new BusinessException("İşlem tamamlanamadı. Lütfen bilgilerinizi kontrol edip tekrar deneyiniz.");
    }
}
