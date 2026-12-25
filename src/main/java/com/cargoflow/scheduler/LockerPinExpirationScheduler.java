package com.cargoflow.scheduler;

import com.cargoflow.service.LockerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Geçerlilik süresi dolan kargo dolabı PIN kodlarını periyodik olarak denetler.
 * Dolapta fiziksel olarak paket bulunuyorsa gözü boş olarak işaretlemez;
 * yalnızca PIN durumunu günceller.
 */
@Component
public class LockerPinExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(LockerPinExpirationScheduler.class);
    private final LockerService lockerService;

    public LockerPinExpirationScheduler(LockerService lockerService) {
        this.lockerService = lockerService;
    }

    @Scheduled(fixedDelay = 300_000, initialDelay = 60_000)
    public void checkExpiredPins() {
        try {
            int updated = lockerService.expireOverduePins();
            if (updated > 0) {
                log.info("Süresi dolan {} adet kargo dolabı PIN kaydı güncellendi.", updated);
            }
        } catch (Exception ex) {
            log.warn("Dolap PIN süre kontrolü sırasında hata oluştu: {}", ex.getMessage());
        }
    }
}
