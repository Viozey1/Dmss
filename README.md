# Bulut Kamera – DMSS 3.0.5 QR incelemesi ve güvenli içe aktarma kapısı

## Sonuç ve kapsam

Bu paket bir DMSS kart şifre çözücüsü **değildir**. Arşivdeki gerçek DEX metot tanımları, Dalvik çağrı komutları ve ELF dinamik sembolleri incelenmiştir. Görüntüden QR okuma, QR metninin uygulama katmanına taşınması ve hesap paylaşımı için tanımlanan veri modelleri kanıtlanmıştır. Cihazın korunan kimlik bilgilerinin çıkarılmasına yönelik bir şifre çözme uygulaması, gizli anahtar veya yetki atlama yolu sağlanmaz. Gönderilen ekran görüntüsündeki gerçek QR içeriği çözülmedi; gerçek seri numarası, parola, hesap veya oturum bilgisi bu pakete kopyalanmadı. Uygulama çalıştırılmadı, ağ isteği gönderilmedi, herhangi bir cihaza bağlanılmadı.

**İncelenen arşiv:** DMSS(2).zip; ana APK DMSS-3.0.5.apk, ARM64 ve ARMv7 mimari paketleri ve XXHDPI kaynak paketi. Ana APK 14 DEX dosyası içerir. Bu incelemede ana APK ve ARM64 paketi kullanıldı.

- Ana APK SHA-256: `bc325e0f1c7cac0562cfbc31e7f1c35c7eefe3ece9aff6cebc7bd6ddc6adfc95`
- ARM64 paket SHA-256: `0d07f1d50bda09ea4d54c86bc5054faa956d0f02dafeafd8cd524c0991b8cc46`

## 1. Doğrulanmış tarama zinciri

Adresler DEX dosyası başlangıcına göre bayt ofsetleridir; çalışan Android işleminin bellek adresleri değildir. “Metot başlangıcı” DEX `code_item` ofseti; “çağrı” ilgili Dalvik invoke komutunun bayt ofsetidir. Obfuscation nedeniyle bazı sınıflar kısa adlarla gösterilir.

| DEX | Sınıf / metot | Metot başlangıcı | Çağrı veya veri erişimi |
|---|---|---:|---|
| classes13.dex | `com.mm.android.deviceaddphone.p_scan.AddScanFragment.initView(View)` | 0x134a64 | 0x134c34 `DHScannerViewEx.setDecodeListener(jr.a)`; 0x134c3e `a(LifecycleOwner)` |
| classes14.dex | `com.mm.android.dhqrscanner.DHScannerViewEx.setDecodeListener(jr.a)` | 0x430f1c | 0x430f4c `BaseScannerView.setHandleDecodeResuleListener(jr.a)`; 0x430f86 `NBZxingView3.setResultListener(jr.a)` |
| classes13.dex | `AddScanFragment.onActivityResult(int,int,Intent)` | 0x134d5c | 0x134db0 `mn.u2.m2(Intent,DHScannerViewEx,boolean,jr.a,com.yunlian.core.utils.d)` |
| classes13.dex | `AddScanFragmentV2.onActivityResult(int,int,Intent)` | 0x134134 | 0x134190 aynı `m2` çağrısı |
| classes13.dex | `mn.u2.m2(...)` | 0x2285e4 | 0x2285f4 `Intent.getData():Uri`; 0x228644 galeri işleyicisi `mn.k2` oluşturulur |
| classes14.dex | `jr.a` callback | soyut | `N1(ir.g):void` ve `z9(ArrayList):void` metotları |
| classes13.dex | `AddScanFragment.N1(ir.g)` | 0x1349f0 | 0x134a18 `ir.g.a:String` okunur; 0x134a20 `mn.u2.t2(String):void` çağrılır |
| classes13.dex | `AddScanFragmentV2.z9(ArrayList)` | 0x133ae8 | 0x133b3c `N1(ir.g)` |
| classes13.dex | `AddScanFragmentV2.N1(ir.g)` | 0x133a3c | 0x133aa4 `ir.g.a:String`; 0x133ae0 `mn.u2.t2(String):void` |
| classes13.dex | `mn.u2.t2(String)` | 0x228d00 | Metin işleme ve JSON dizi oluşturma çağrıları mevcut. Bu tek başına kart türü, şifreleme, alan eşlemesi veya yetkilendirme sonucunu kanıtlamaz. |

`classes14.dex` içindeki `ir.g` modeli iki alan içerir: `a:java.lang.String` ve `b:android.graphics.Bitmap`. Bu **tarayıcı sonucu** modelidir, çözülmüş cihaz verisi değildir. `DHScannerViewEx.a(LifecycleOwner)` içinde Camera lifecycle ve `nbzxing.cameraview.CameraView` çağrıları, `b(LifecycleOwner)` içinde `MLCameraScanner` ve CameraX `unbindAll` görülür. Bunlar uygulamanın tarama seçenekleridir, yüklenen QR için hangi yolun seçildiği Android üzerinde gözlenmedi.

## 2. Yerel QR görüntü işleme

Ana APK, `classes.dex`, `com.dh.opencv_qrcode.QRCodeDecoder`:

| Java bildirimi | DEX çağrı kanıtı | ARM64 ELF sembol değeri |
|---|---|---:|
| `native long nCreateDecoder(String,String,String,String)` | Constructor `0x35a7dc`, çağrı `0x35a8a2` | `Java_com_dh_opencv_1qrcode_QRCodeDecoder_nCreateDecoder` = `0x31ac70` |
| `native void nDetect(long,Bitmap,long)` | `a(Bitmap,ArrayList)` `0x35a8b0`, çağrı `0x35a8da` | `Java_com_dh_opencv_1qrcode_QRCodeDecoder_nDetect` = `0x31be20` |
| `native void nDelete(long)` | native bildirim | `Java_com_dh_opencv_1qrcode_QRCodeDecoder_nDelete` = `0x31b070` |

ELF: `config.arm64_v8a.apk!/lib/arm64-v8a/libopencv_qrcode.so`. Bunlar QR görüntü işlemenin JNI girişleridir; cihaz kartı şifre çözme JNI fonksiyonları olarak kabul edilmemelidir. Dört `String` parametresinin gerçek değerleri/semantiği teyit edilmemiştir. APK'da ayrıca `classes12.dex` içindeki `com.google.android.libraries.barhopper.BarhopperV3` sınıfının görüntü tanıma native bildirimi `recognizeBitmapNative(long, Bitmap, RecognitionOptions):byte[]` bulunur. Bu sınıfın gönderilen örnekte çalıştığı doğrulanmadı.

`libCommonSDK.so`, `libEncryptorP.so`, `libjninetsdk.so` ve `libnetsdk.so` paket içeriğinde bulunur. Mevcudiyetleri, belirli bir kart şifreleme algoritması kullandıklarını kanıtlamaz. Kartın kriptografik algoritması, KDF, IV/nonce, anahtar değerleri, şifre çözme JNI çağrıları ve gerçek kart örneğinin ayrıştırılmış veri modeli bu çalışmada doğrulanmış değildir.

## 3. Kart ile hesap paylaşımı arasındaki fark

Dahua'nın dokümantasyonuna göre cihaz listesi dışa aktarma kartına isteğe bağlı parola konabilir. Hesap paylaşımı ise, cihaz sahibinin başka bir hesaba belirli izinler vermesidir. Bunları tek mekanizma saymamak gerekir.

APK'da `classes13.dex`, `com.mm.android.deviceaddphone.p_qrcard.ImportQRCodeDePwdFragment` sınıfı vardır. `initView(View)` (`0x130b5c`) içinde `ClearPasswordEditText` türüne dönüşüm (`0x130be0`) ve giriş filtresi (`0x130c14`) doğrulandı. Bu parola ekranının varlığını kanıtlar; örnek kartın hangi tür olduğu ya da parola gerektirip gerektirmediği teyit edilmedi. `classes14.dex` içindeki `DeviceLabelActivity` için `buildLocalDeviceQrCode`, `buildCloudDeviceQrCode` ve `buildRemoteQrCode` isimli coroutine sınıfları da görülür. İsimler sınıf mevcudiyetinin kanıtıdır, bu üç üretim yolunun gerçek kart formatları çözülmüş değildir.

`classes12.dex`, `com.hsview.client.api.share.device` altında ayrı bir paylaşım API'sinin veri sınıfları:

| Sınıf | DEX'te tanımlanan alanlar |
|---|---|
| `GenerateQRCode$RequestData` | `channelId`, `deviceId`, `functions`, `productId` (String) |
| `GenerateQRCode$ResponseData` | `code`, `type` (String), `expireTime` (long) |
| `GetQRCodeInfo$RequestData` | `code` (String) |
| `GetQRCodeInfo$ResponseData` | `channelId`, `deviceId`, `functions`, `nickname`, `productId` (String) |
| `SetQRCodeShare$RequestData` | `code` (String) |
| `SetQRCodeShare$ResponseData` | `_nouse` (int) |

Bunların örnekteki cihaz dışa aktarma QR'ının çözümü olduğunu gösteren çalışma zamanı kanıtı yoktur. `deviceId` ile cihaz SN'sini eşit kabul etmeyin. Bu modellere bakarak parola veya yetki türetmeyin.

Kaynaklar (ürün dokümantasyonu):
- https://dahuawiki.com/DMSS/export_devices
- https://www.dahuatech.com/products/software/dolynk-cloud/dolynk-product/dmss
- https://dahuawiki.com/DMSS/Add_Dahua_Device_via_P2P

## 4. Bulut Kamera'ya aktarılabilen kod

`src/main/java/com/bulutkamera/qr/QrImportGate.java` bağımsız, özgün Java sınıfıdır. DMSS'in gizli kodunun kopyası değildir. Java standart kütüphanesi dışında bağımlılığı yoktur. Bulut Kamera'nın mevcut QR okuyucusunun döndürdüğü metin ile kullanılır. Kamera ve galeri için mevcut okuyucuyu koruyun. Android projesinin kendi paket yapısına göre sınıf paketini uyarlayın.

Kotlin kullanım örneği:

```kotlin
val result = QrImportGate.route(rawQrText, selectedMode)
when (result.route()) {
    QrImportGate.Route.CONFIRM_SERIAL -> {
        // Kullanıcı seri adayını cihaz etiketiyle karşılaştırıp doğrular.
        // Sonrasında mevcut yetkili cihaz ekleme/doğrulama akışına geçilir.
    }
    QrImportGate.Route.AUTHORIZED_IMPORT_REQUIRED -> {
        // Üreticinin desteklenen, hesabın izinlerini doğrulayan aktarım
        // yöntemini kullan. Bu pakette böyle bir SDK/deşifre adaptörü yok.
        // Desteklenen adaptör bulunmuyorsa içe aktarma tamamlanmaz.
    }
    QrImportGate.Route.INVALID -> {
        // Kullanıcıya etiketin okunamadığını bildir.
    }
}
```

`selectedMode` QR içeriğinden otomatik tahmin edilmez; kullanıcı fiziksel cihaz etiketi veya DMSS dışa aktarma/paylaşımı seçeneklerinden birini seçer. Seri adayı için 8–32 alfanümerik karakter kısıtı örnek giriş politikasıdır, Dahua formatının kesin doğrulaması değildir. Opaque paylaşım QR'ı seri numarası gibi işleme alınmaz. QR metnini/kimlik bilgilerini loglamayın. Hesap paylaşımında sahip tarafından verilen izinleri üreticinin desteklediği mekanizma üzerinden kullanın. Cihaz etiketi için mevcut yetkili oturum açma adımı zorunlu kalır.

## 5. Test

`src/test/java/.../QrImportGateTest.java` 10 sentetik giriş testi içerir. OpenJDK 21 ile sınıf derlendi (Java 8 kaynak/hedef seçeneği); test sınıfı ve 10 test çalıştırıldı. Derleyici eski kaynak/hedef sürümüyle ilgili uyarılar verdi. Bu, Android APK derlemesi veya gerçek DMSS kartı uyumluluk testi değildir. `test-results.txt` gerçek test çıktısıdır. Yerel standart JDK kurulumu ile:

```sh
mkdir -p out
javac -d out src/main/java/com/bulutkamera/qr/QrImportGate.java src/test/java/com/bulutkamera/qr/QrImportGateTest.java
java -cp out com.bulutkamera.qr.QrImportGateTest
```

GitHub deposuna değişiklik yapılmadı, APK derlenmedi.
