/**
 * CargoFlow Animasyonlu Kurye Dağıtıma Çıkarma Ekranı
 * Animasyon yalnızca backend veri tabanı işlemi başarıyla tamamlandığında başlar.
 * Gerçek GPS yerine görsel simülasyon olduğu ekranda açıkça belirtilir.
 */
(function () {
    'use strict';

    window.cfTriggerDispatch = async function (gonderiId, cikisSube, varisSube, takipNo) {
        const btn = document.getElementById('btnDispatchAnimated');
        const noteInput = document.getElementById('durumAciklamaInput');
        const aciklama = noteInput ? noteInput.value.trim() : 'Gönderi kurye ile dağıtıma çıkarıldı.';

        if (btn) {
            btn.disabled = true;
            btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2"></span>İşleniyor...';
        }

        try {
            const params = new URLSearchParams();
            params.append('yeniDurum', 'DAGITIMDA');
            params.append('aciklama', aciklama || 'Gönderi kurye ile dağıtıma çıkarıldı.');

            const resp = await fetch(`/api/gonderi/${gonderiId}/durum`, {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/x-www-form-urlencoded',
                    ...window.cfCsrfHeader()
                },
                body: params.toString()
            });

            const data = await resp.json();
            if (!resp.ok || !data.basarili) {
                window.cfToast(data.mesaj || 'Gönderi dağıtıma çıkarılamadı.', 'error');
                if (btn) {
                    btn.disabled = false;
                    btn.innerHTML = '<i class="bi bi-bicycle me-2"></i>Dağıtıma Çıkar';
                }
                return;
            }

            // Backend işlemi başarılı! Animasyon penceresi açmadan standart bildirim göster ve ekranı güncelle.
            window.cfToast(data.mesaj || 'Gönderi başarıyla dağıtıma çıkarıldı.', 'success');
            setTimeout(() => window.location.reload(), 1000);

        } catch (err) {
            window.cfToast('Bağlantı sırasında bir sorun oluştu. Lütfen tekrar deneyiniz.', 'error');
            if (btn) {
                btn.disabled = false;
                btn.innerHTML = '<i class="bi bi-bicycle me-2"></i>Dağıtıma Çıkar';
            }
        }
    };
})();
