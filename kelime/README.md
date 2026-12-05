# DeutschAkademie – Kelime kartları

519 Almanca kelime ve kalıp. Mobil kaydırma, kart düzenleme, aralıklı tekrar, çoktan seçmeli test, kelime bankası, ilerleme ekranı ve dışa aktarma.

GitHub Pages altında /deutschflow/kelime/ adresinde çalışır. Kişisel veriler bu depoya yazılmaz. Supabase Auth ile resmi Google OAuth girişi yapılır; satır düzeyi erişim kuralları yalnızca oturum sahibine izin verir. config.js yalnızca istemci için tasarlanmış public anon anahtarını içerir; service-role veya özel anahtar kullanılmaz.

Deneme modu geçicidir. Kalıcı ilerleme için doğrulanmış e-posta hesabıyla giriş yapın.


## Google ile giriş

Google OAuth için PKCE akışı ve güvenli dönüş kodu değişimi kullanılmaktadır.
Google Cloud Console'da bir Web application OAuth istemcisi oluşturun; izin verilen yönlendirme adresi Supabase projesinin Auth callback adresi olmalıdır.
Supabase Dashboard > Authentication > Sign In / Providers > Google bölümüne istemci ID ve secret ekleyin.
Authentication > URL Configuration altında uygulama adresini (https://mealigezik.github.io/deutschflow/kelime/) yönlendirme listesine ekleyin.
Google istemci secret değerini GitHub deposuna koymayın.
Google sağlayıcısı Supabase'de etkinleşene kadar düğme devre dışı kalır. Uygulama parola toplamaz; giriş işlemi Google'ın kendi resmi sayfasında gerçekleşir.
