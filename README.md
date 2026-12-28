# DOS Sayım 2.3.0

Android 8 ve üzeri için çevrimdışı demirbaş uygulaması. Kotlin, Jetpack Compose, Room, CameraX ve ML Kit kullanır. Canlı Excel ve FileMaker eşitlemesi bu sürümde yoktur.

## Sahada kullanım

1. **MÜŞTERİ KAYITLARI** ekranındaki indirme simgesiyle müşteri Excel’ini seçin. İlk çalışma sayfasının ilk dolu satırında başlıklar bulunmalıdır. Aynı dosyanın tekrarında birebir eşleşen satırlar atlanır. Alanları aynı olan tek bir eski kayıtta plaka veya seri numarası varsa boş cari kod tamamlanır.
2. Müşteri kartına dokununca **KAYIT EKLE** formu taslak olarak açılır. Müşteri barkodu plaka olarak kullanılır. Barkod yoksa seri numarası alınır. Cari kod ve farklı bir seri numarası varsa bilgi kartında görünür. Demirbaş barkodunu ayrıca okutun veya girin.
3. Boş bir **KAYIT EKLE** formunda **PLAKA / SERİ NO** alanına yazın veya kamerayı kullanın. Eşleştirme büyük ve küçük harf, boşluk ve tire farklarını yok sayar. Önce demirbaş seri numarası, ardından müşteri barkodu, bulunamazsa müşteri seri numarası karşılaştırılır.
4. **KAYDI GETİR** kayıtlı demirbaşı açar. Yalnızca müşteri verisi eşleşirse dolu bilgileri taslağa taşır. Birden çok müşteri eşleşirse seçim yapılır. **SÜTUNLARI TEMİZLE** formu sıfırlar, veritabanından satır silmez.
5. **FOTOĞRAF** bölümünde **KAMERA** ile çekim yapabilir veya **GALERİ** ile bir resim seçebilirsiniz. Kamera ekranının sol altındaki simge de galeriyi açar. Katalog ve sayım formlarında da bu seçenekler bulunur.
6. Ürün adı, pozitif barkod, pozitif adet ve lokasyonu kontrol edin. **KAYDI OLUŞTUR** veya **GÜNCELLE** ile işlemi tamamlayın. Formda beklemek ve odak değişimi kayıt oluşturmaz.
7. **TÜM KAYITLAR** ekranında genel arama metnini girip **BUL** düğmesine dokunun. Kartlar eşleşen tüm alanları gösterir. Seri numarası bu aramada **PLAKA** olarak etiketlenir.
8. **KAYDA GİT** veya bir demirbaş kartına dokunun. **KAYDI DÜZENLE** formu aynı kaydı açar. **GÜNCELLE** açık kayda değişiklikleri işler. Geri döndüğünüzde arama, filtreler ve sıralama korunur.
9. **KAYDI KOPYALA** açık ve kaydedilmiş demirbaşın konumunda tek bir kayıt oluşturur. Örneğin A-01’deki 125 numaralı demirbaşın kopyası A-01’de 126 olur. Plaka ve seri numarası boş bırakılır, adet 1 olur. Değişiklik yaptıysanız önce **GÜNCELLE**’ye dokunun.
10. **İŞLEMLER → TOPLU KOPYALA** aynı kuralla art arda 1–1000 kopya ekler. Aralıktaki bir barkod kullanılıyorsa hiçbir kopya kaydedilmez. Kopyalama tamamlanınca son kopya açılır.

## Sayım durumu ve lokasyon

- **MÜŞTERİ KAYITLARI** ekranında yeşil **SAYILDI** ve kırmızı **SAYILMADI** etiketleri cihazdaki demirbaş kayıtlarına göre güncellenir. Taslaklar sayılmaz. Bir plaka değiştirilir veya silinirse liste yeniden hesaplanır.
- Eşleştirmede müşteri plaka/barkod alanı kullanılır. Boşsa kayıt formunda olduğu gibi seri numarasına bakılır. Boş değerler eşleşmez. Harf büyüklüğü, boşluk ve tire farkları dikkate alınmaz. Lokasyon eşleşmesi aranmaz.
- **TÜMÜ**, **SAYILDI** ve **SAYILMADI** kutuları aramanıza uyan müşteri satırlarının sayısını gösterir. Filtrelemek için kutuya dokunun. Aynı plakaya sahip iki müşteri satırı ayrı ayrı sayılır.
- **TÜM KAYITLAR** ekranında **LOKASYON KODU** alanına tam kodu yazın veya konum simgesine dokunup listeden seçin. Seçim listesi her lokasyondaki toplam demirbaş kaydı sayısını gösterir. Ana listedeki sonuçlar genel arama, barkod aralığı ve diğer filtrelerle birlikte daraltılır. X simgesi lokasyon filtresini, **TEMİZLE** tüm filtreleri kaldırır.

## Ayarlar

- **Demirbaş tanımları** bölümünde kategorileri ve lokasyonları düzenleyin.
- **Demirbaş aktarımı** bölümünde Excel dosyasından veri alın, kayıtları veya fotoğrafları paylaşın. **Excel şablonunu kaydet** ile boş XLSX dosyası oluşturun.
- **Fotoğraf** bölümünden cihaz tanıma ayarlarına ulaşın.
- **Kayıt silme** işlemi demirbaş kayıtlarını kalıcı olarak siler. Müşteriler, kategoriler ve lokasyonlar korunur.

## Dosyalar ve veriler

- Müşteri XLSX sütunları Kategori, Ürün Adı, Marka, Model, Seri No, Barkod (veya Plaka), Adet, Lokasyon No, Zimmet ve Cari Kod şeklindedir. Sıra değişebilir. Açılmış XLSX içeriği en fazla 32 MiB olabilir.
- Cari kod metin olarak dışa aktarılır. Kaynak dosyada uzun kodlar için **Metin** hücre biçimi kullanın. Excel’in daha önce yuvarladığı rakamlar geri getirilemez. Var olan satırlara eksik cari kod eklemek için özgün dosyayı yeniden içe aktarın.
- Eski UTF-8 CSV biçimi için başlık `kategori,urunAdi,marka,model,seriNo,barkod,adet,lokasyonNo,zimmet` olmalıdır. Müşteri verileri APK’ya veya Git’e gömülmez.
- Room 10 → 11 geçişi yalnızca müşteri tablosuna boş cariKod sütunu ekler. Daha eski şemalar için geçiş tanımlı değildir. Sürüm değiştirmeden önce kayıt ve fotoğrafları dışa aktarın. Farklı imzalı kurulu uygulamayı yedek almadan kaldırmayın.
- Ek rakam satırı yalnızca plaka alanına dokununca açılır. Diğer alanlar sistem klavyesini kullanır. API anahtarları ve teknik model kimlikleri yazıldıkları biçimde kalır.

## Derleme ve imza

JDK 21, Android SDK 34 ve Build Tools 35.0.0 ile sınandı. İmzalama için özgün `debug.keystore` dosyasını proje kökünde yerel tutun ve parolayı oturumun `DOS_SIGNING_PASSWORD` değişkenine sağlayın. SDK yolunu yerel `local.properties` dosyasında `sdk.dir` ile belirtin.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleRelease
.\scripts\Sign-Release.ps1 -BuildTools "C:/Android/Sdk/build-tools/35.0.0"
```

Betik, eski Android debug sertifikasının SHA-256 özetini kontrol eder ve farklı bir anahtarla dağıtım dosyası üretmez. Uygulama release modunda derlenir. Bu imza şirket içi APK güncellemesi için korunur. Anahtarı Git’e eklemeyin, ayrı ve güvenli bir yedeğini saklayın.

Çıktı `dist/DOS-Sayim-2.3.0.apk` konumundadır. Önceki APK elinizdeyse `scripts/Test-Update.ps1` ile önceki ve yeni paket kimliklerini, sürüm kodlarını ve sertifikaları karşılaştırabilirsiniz. `python scripts/test_migration.py` derleme sonrasında örnek verilerle SQL geçişini denetler.

Demirbaş Excel yedeğini **AYARLAR → EXCEL’DEN İÇE AKTAR** ile yükleyebilirsiniz. Eski ID sütunlu dosyalar ve ID içermeyen şablonlar başlığa göre okunur. Temiz kurulumda eski fotoğraf yolları dosyaları geri getirmez. Fotoğrafların yedeğini ayrıca saklayın.
