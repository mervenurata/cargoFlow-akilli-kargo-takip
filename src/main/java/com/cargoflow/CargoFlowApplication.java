package com.cargoflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * CargoFlow Akıllı Kargo Takip Sistemi ana başlangıç sınıfı.
 * Zamanlanmış görevleri (ör. süresi dolan dolap PIN kontrolü) etkinleştirir.
 */
@SpringBootApplication
@EnableScheduling
public class CargoFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(CargoFlowApplication.class, args);
    }
}
