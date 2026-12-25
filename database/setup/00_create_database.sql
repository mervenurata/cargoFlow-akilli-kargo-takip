-- ============================================================================
-- CargoFlow Akıllı Kargo Takip Sistemi
-- 00_create_database.sql : Veri Tabanı, Kullanıcı ve Eklenti Kurulumu
-- ============================================================================
-- NOT: Bu script yalnızca manuel pgAdmin/psql kurulumu için kullanılır.
--      Spring Boot başlatıldığında Flyway migration dosyaları (V1..V8)
--      otomatik olarak çalışır. Veri tabanını oluşturduktan sonra
--      uygulamayı doğrudan başlatabilirsiniz.
-- ============================================================================

-- Uygulama kullanıcısı (varsa yeniden oluşturulmaz)
DO $$
BEGIN
    IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'cargoflow_user') THEN
        CREATE USER cargoflow_user WITH PASSWORD 'cargoflow_pass';
    END IF;
END
$$;

-- Ana veri tabanı
CREATE DATABASE cargoflow_db
    WITH OWNER = cargoflow_user
         ENCODING = 'UTF8'
         TEMPLATE = template0;

-- Entegrasyon testi veri tabanı (isteğe bağlı)
CREATE DATABASE cargoflow_test_db
    WITH OWNER = cargoflow_user
         ENCODING = 'UTF8'
         TEMPLATE = template0;

-- Yetkilendirmeler
GRANT ALL PRIVILEGES ON DATABASE cargoflow_db TO cargoflow_user;
GRANT ALL PRIVILEGES ON DATABASE cargoflow_test_db TO cargoflow_user;

-- NOT: cargoflow_db veri tabanına bağlandıktan sonra pgcrypto eklentisi
-- V1__create_tables.sql içerisinde etkinleştirilir:
--   CREATE EXTENSION IF NOT EXISTS pgcrypto;
