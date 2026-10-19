# DeutschFlow — Almanca B2 + C1 Ders Takip Uygulaması

**Hazır mobil uyumlu PWA**. Kaynak: `Almanca_B2_C1_Ders_Takip_GOOGLE_SHEETS_UYUMLU.xlsx`. Excel'deki **107 ders, 107 özgün YouTube bağlantısı, B2 / B2–C1 / C1 sınıflandırması ve ilk 13 tamamlanan ders** uygulamaya aktarılmıştır.

## Özellikler

- Telefon, tablet ve bilgisayar için uyumlu tasarım
- Doğrudan YouTube videosuna açılan **sıradaki ders**
- Tüm derslerde tamamlandı / yapılacak durumu ve ders notları
- Seviye, tamamlanma durumu ve ders adına göre filtreleme
- Güncel ilerleme, haftalık hedef, tahmini bitiş tarihi ve ilerleme grafikleri
- Plan başlangıç tarihi girildiğinde **öndesin / geridesin / plandasın** analizi
- İnternet olmadan ders listesini kullanma (YouTube için internet gerekir)
- Tarayıcıda otomatik yerel kayıt, JSON olarak yedek dışa / içe aktarma
- **İsteğe bağlı** Supabase hesabı ile cihazlar arasında senkronizasyon
- Android / iPhone ana ekrana eklenebilme (PWA)

> Ders seviyesi etiketleri bir çalışma rehberidir; Goethe sınavlarının kesin bir gramer müfredatı değildir. Excel'de tamamlanmış 13 dersin tarihleri bilinmediğinden haftalık istatistiklere geriye dönük tarih eklenmemiştir.

## 1. Önce bilgisayarında dene

Dosyaları açmak için yerel HTTP sunucusu kullan:

```bash
cd DeutschFlow_B2_C1_PWA
python -m http.server 8000
```

Tarayıcıda `http://localhost:8000/` aç. Çift tıklayıp `file://` yoluyla açmak JavaScript modülleri nedeniyle çalışmayabilir. Telefondan kullanmak için aşağıdaki GitHub Pages adımlarını uygula.

## 2. GitHub Pages'te yayımla (ücretsiz statik site)

1. GitHub'da örneğin `deutschflow` adında yeni bir repo oluştur. GitHub Free kullanıyorsan **Public** seç (uygulama kodu public olur; kişisel ders notları repoya yazılmaz).
2. Bu klasördeki **tüm dosya ve klasörleri**, `index.html` repo kökünde olacak şekilde yükle ve commit yap.
3. GitHub repo sayfanda **Settings → Pages → Build and deployment → Source: Deploy from a branch → main / (root) → Save**.
4. GitHub'ın gösterdiği HTTPS sayfa bağlantısını aç. Genel biçim `https://KULLANICI.github.io/deutschflow/` olur.
5. Telefonunda o HTTPS adresini ziyaret et:
   - **Android / Chrome:** ⋮ menüsü → “Uygulamayı yükle” veya “Ana ekrana ekle”.
   - **iPhone / Safari:** Paylaş → “Ana Ekrana Ekle”.

**Önemli:** Bu aşamada kayıtlar sadece kullandığın tarayıcının yerel depolamasındadır. Aynı siteyi başka cihazda açmak tek başına ilerlemeyi taşımaz. İstersen Ayarlar → JSON yedeği indir → diğer cihazda Yedek yükle ile **manuel aktarabilirsin**. Otomatik eşitleme için 3. adım.

## 3. Cihazlar arasında otomatik senkron (isteğe bağlı)

Önerilen altyapı: **Supabase Auth + Postgres**, her kullanıcının verisi kendi hesabında tutulur.

1. [supabase.com](https://supabase.com) üzerinde proje aç. Projenin hazır olmasını bekle.
2. **SQL Editor** aç, projedeki `supabase-setup.sql` içeriğini yapıştırıp **Run** de. Bu, iki tabloyu ve **Row Level Security** (kullanıcı izolasyonu) kurallarını ekler.
3. **Project Settings → API / API Keys** bölümünden **Project URL** ve **publishable key** (varsa `anon` public key de kullanılabilir) değerlerini bul.
4. `cloud-config.js` dosyasını düzenle:

   ```js
   export const SUPABASE_URL = "https://PROJE_ID.supabase.co";
   export const SUPABASE_ANON_KEY = "PUBLISHABLE_VEYA_ANON_PUBLIC_KEY";
   ```

5. Supabase → **Authentication → URL Configuration** içinde **Site URL**'yi yayımladığın GitHub Pages adresi yap. Gerekiyorsa aynı adresi **Redirect URLs** listesine de ekle (sonunda `/` olan sürüm dahil).
6. Supabase → **Authentication → Providers → Email** açık olsun. Varsayılan e-posta doğrulaması etkinse gelen doğrulama e-postasındaki bağlantıyı aç.
7. Düzenlediğin `cloud-config.js` dosyasını GitHub'a yükleyip güncelle. PWA eski sürümü açıyorsa sayfayı yenile veya bir süre sonra yeniden aç.
8. Uygulamada **☁ Hesap → Hesap oluştur** ve e-posta/şifre ile giriş yap. Başka cihazda aynı hesapla giriş yap.

Bundan sonra çevrim içiyken değişiklikler otomatik kaydedilir. İnternet kesilirse değişiklikler cihazda kuyrukta kalır; bağlantı dönünce aktarılmaya çalışılır. Açık olan diğer cihaz uygulamayı yeniden açtığında, görünür olduğunda ya da yaklaşık 1 dakika içinde senkron kontrolü yapar.

### Güvenlik

- `cloud-config.js` içindeki **publishable** / **anon** key bilinçli şekilde herkese açıktır; bu bir gizli anahtar değildir. Gizliliği veritabanındaki **RLS** kuralları sağlar.
- **Asla** Supabase `service_role` / `secret` key'i web sitesine veya GitHub'a ekleme.
- Veritabanı politikalarını çalıştırmadan senkron özelliğini kullanma.
- Kullanıcı hesap şifresi JSON yedeğine eklenmez.
- Public GitHub Pages site kodu herkese görünür; uygulamanın kişisel notları yalnızca cihazda veya güvenlik kurallarıyla korunmuş bulut tablosunda saklanır.
- İki cihazda aynı dersi eş zamanlı düzenlersen en son yüklenen değişiklik geçerli olabilir. Büyük değişikliklerden önce JSON yedeği al.

## 4. Verileri kaybetmemek için

Ayarlar → **JSON yedeği indir**; indirdiğin dosyayı kendi saklama alanında koru. Tarayıcı verileri temizlenirse ve buluta bağlanmamışsan ilerleme kaybolabilir. Başka cihazda **Yedek yükle** dosyasını seçebilirsin. Yedek içe aktarma mevcut ders kayıtlarının yerine geçer.

## Dosyaların görevi

| Dosya | İşlev |
|---|---|
| `index.html` | Uygulama ekranı |
| `styles.css` | Mobil/masaüstü tasarım |
| `app.js` | Takip, hedef, notlar, yedek ve bulut mantığı |
| `data.js` | Excel'den aktarılan 107 ders, video bağlantıları, seviye bilgileri |
| `data.json` | Ders verilerinin JSON yedeği |
| `cloud-config.js` | İsteğe bağlı Supabase adresi ve public key |
| `supabase-setup.sql` | Kullanıcıya özel veri tabloları ve güvenlik politikaları |
| `sw.js` | Offline uygulama önbelleği |
| `manifest.webmanifest`, `icons/` | PWA simgeleri ve yükleme ayarları |
| `build_assets.py` | Kaynak Excel'den ders verisi/simgeleri oluşturmak için geliştirici yardımcı aracı (normal çalıştırma için gerekmez) |

### Teknik notlar

- Ek bir build adımı ya da Node kurulumuna gerek yoktur: saf HTML/CSS/JS, `type="module"` ile çalışır.
- GitHub Pages alt dizinine uygun göreli URL'ler kullanır.
- Web app manifest ve Service Worker ile PWA işlevi için HTTPS gerekir (localhost istisnadır).
- YouTube bağlantıları harici sitede açılır.
- Kodda haricî JavaScript yalnızca bulut seçeneği etkinleştirilirse Supabase JS SDK'sı için yüklenir.

## Kaynak bağlantıları

- [GitHub Pages yayını](https://docs.github.com/en/pages/getting-started-with-github-pages/configuring-a-publishing-source-for-your-github-pages-site)
- [Supabase Auth](https://supabase.com/docs/guides/auth/passwords)
- [Supabase RLS](https://supabase.com/docs/guides/database/postgres/row-level-security)
- [PWA ana ekrana ekleme](https://web.dev/learn/pwa/installation)

Keyifli çalışmalar! **Viel Erfolg!**
