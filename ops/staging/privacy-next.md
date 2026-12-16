# DeutschNivo 0.0.0.0.2 geliştirme sürümü için ek açıklama

Bu metin test yapılandırmasını açıklar. Yayındaki 0.0.0.0.1 için geçerli değildir.

Misafir kartları ve öğrenme geçmişi cihazda kalır. Google ile giriş isteğe bağlıdır.
Google kimlik doğrulamasını, Supabase hesap ve veri hizmetlerini sağlar. Uygulama
mevcut hesap kimliğine göre ayrı bir cihaz profili açar. Misafir kayıtları otomatik
aktarılmaz. Oturum kapatıldığında cihazdaki hesap kayıtları saklanır. Paylaşılan
bir cihazda uygulama verilerini temizlemek, eşitlenmemiş kayıtları da silebilir.

Eşitlemeyi onayladığınızda kişisel kelimeler, yazdığınız cümleler, koleksiyonlar,
favoriler, değerlendirmeler, test sonuçları ve çalışma geçmişi hesabınıza bağlı
olarak Supabase'e HTTPS ile aktarılır. İlk eşitlemede web hesabınızdaki tekrar geçmişi
okunabilir. Mevcut yerel değerlendirmeler korunur. Birbirinden bağımsız değişiklikler
birleştirilir. Aynı alan üzerinde çakışma olursa aktarım durur. Çıkış yapmak hesap silme talebi oluşturmaz.

Yapay zekâ önerileri isteğe bağlıdır. Desteklenen cihazlarda yüklü Gemini Nano modeli
Almanca sözcüğü ve hedef dili cihazda işler. Öneriler yanlış olabilir. Kaydetmeden önce
gözden geçirin. Uygulama öneri almak için sözcüğü bir dış model sunucusuna göndermez.
Kaydedilen kişisel kelimeler, eşitlemeyi onayladığınızda hesabınıza aktarılır.
Google ML Kit çalışma durumu ve tanılama bilgilerini işleyebilir. Almanca seslendirme
cihazdaki çevrimdışı sesi kullanır.

[Hesap silme talebi](https://deutschnivo.bilgepanter.com/kelime/delete-account.html)
ve [iletişim](mailto:bilgepanter@gmail.com).

## Yayın öncesi iç kontrol

- Google ML Kit tanılama ve cihaz tanımlayıcılarını son paketle karşılaştırın.
  https://developers.google.com/ml-kit/android-data-disclosure Geliştirme metnini doğrudan yayımlamayın.
- Play formunu tüm dağıtılan sürümlere göre denetleyin. Hesap bilgileri, kullanıcı
  kimlikleri, kullanıcı içerikleri, uygulama etkinliği, varsa ses kayıtları ve
  üçüncü tarafa aktarım amaçlarını ayrı ayrı doğrulayın.
- Hesap silme talebini, uzaktaki hesap ve ilişkili kayıtların silinmesini ve cihaz
  kopyasının nasıl yönetileceğini sentetik hesapla sınayın.
