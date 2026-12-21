# DOS Sayım 2.0.0

Android 8 ve üzeri için çevrimdışı demirbaş uygulaması. Kotlin, Jetpack Compose, Room, CameraX ve ML Kit kullanır. Canlı Excel ve FileMaker eşitlemesi bu sürümde yoktur.

## Sahada kullanım

1. **MÜŞTERİ KAYITLARI** ekranındaki indirme simgesiyle müşteri Excel’ini seçin. İlk çalışma sayfasının ilk dolu satırında başlıklar bulunmalıdır. Aynı dosyanın tekrarında birebir eşleşen satırlar atlanır. Alanları aynı olan tek bir eski kayıtta plaka veya seri numarası varsa boş cari kod tamamlanır.
2. **KAYIT EKLE** ekranında **PLAKA / SERİ NO** alanına yazın veya kamerayı kullanın. Eşleştirme büyük ve küçük harf, boşluk ve tire farklarını yok sayar. Önce demirbaş seri numarası, ardından müşteri barkodu, bulunamazsa müşteri seri numarası karşılaştırılır.
3. **KAYDI GETİR** kayıtlı demirbaşı açar. Yalnızca müşteri verisi eşleşirse dolu bilgileri taslağa taşır. Birden çok müşteri eşleşirse seçim yapılır. **SÜTUNLARI TEMİZLE** formu sıfırlar, veritabanından satır silmez.
4. Ürün adı, pozitif barkod, pozitif adet ve lokasyonu kontrol edin. **KAYDET** veya **GÜNCELLE** ile işlemi tamamlayın. Formda beklemek ve odak değişimi kayıt oluşturmaz.
5. **TÜM KAYITLAR** ekranında genel arama metnini girip **BUL** düğmesine dokunun. Kartlar eşleşen tüm alanları gösterir. Seri numarası bu aramada **PLAKA** olarak etiketlenir.

## Dosyalar ve veriler

- Müşteri XLSX sütunları Kategori, Ürün Adı, Marka, Model, Seri No, Barkod (veya Plaka), Adet, Lokasyon No, Zimmet ve Cari Kod şeklindedir. Sıra değişebilir. Açılmış XLSX içeriği en fazla 32 MiB olabilir.
- Cari kod metin olarak dışa aktarılır. Kaynak dosyada uzun kodlar için **Metin** hücre biçimi kullanın. Excel’in daha önce yuvarladığı rakamlar geri getirilemez. Var olan satırlara eksik cari kod eklemek için özgün dosyayı yeniden içe aktarın.
- Eski UTF-8 CSV biçimi için başlık `kategori,urunAdi,marka,model,seriNo,barkod,adet,lokasyonNo,zimmet` olmalıdır. Müşteri verileri APK’ya veya Git’e gömülmez.
- Room 10 → 11 geçişi yalnızca müşteri tablosuna boş cariKod sütunu ekler. Daha eski şemalar için geçiş tanımlı değildir. Sürüm değiştirmeden önce kayıt ve fotoğrafları dışa aktarın. Farklı imzalı kurulu uygulamayı yedek almadan kaldırmayın.
- Sistem klavyesine ek olarak odaklanan kayıt alanının altında kaydırılabilen rakam satırı bulunur. API anahtarları ve teknik model kimlikleri yazıldıkları biçimde kalır.

## Derleme ve imza

JDK 21, Android SDK 34 ve Build Tools 35.0.0 ile sınandı. İmzalama için özgün `debug.keystore` dosyasını proje kökünde yerel tutun ve parolayı oturumun `DOS_SIGNING_PASSWORD` değişkenine sağlayın. SDK yolunu yerel `local.properties` dosyasında `sdk.dir` ile belirtin.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease
.\scripts\Sign-Release.ps1 -BuildTools "C:/Android/Sdk/build-tools/35.0.0"
```

Betik, eski Android debug sertifikasının SHA-256 özetini kontrol eder ve farklı bir anahtarla dağıtım dosyası üretmez. Uygulama release modunda derlenir. Bu imza şirket içi APK güncellemesi için korunur. Anahtarı Git’e eklemeyin, ayrı ve güvenli bir yedeğini saklayın.

Çıktı `dist/DOS-Sayim-2.0.0.apk` konumundadır. Önceki APK elinizdeyse `scripts/Test-Update.ps1` ile önceki ve yeni paket kimliklerini, sürüm kodlarını ve sertifikaları karşılaştırabilirsiniz. `python scripts/test_migration.py` derleme sonrasında örnek verilerle SQL geçişini denetler.

Demirbaş Excel yedeğini **AYARLAR → EXCEL’DEN İÇE AKTAR** ile yükleyebilirsiniz. Eski ID sütunlu dosyalar ve ID içermeyen şablonlar başlığa göre okunur. Temiz kurulumda eski fotoğraf yolları dosyaları geri getirmez. Fotoğrafların yedeğini ayrıca saklayın.
