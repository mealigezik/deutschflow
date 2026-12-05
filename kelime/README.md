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

## ChatGPT ile otomatik kelime ekleme

İlk 519 kartın kimlikleri sabittir. Yeni kelimeler Supabase `public.deutschakademie_cards` kataloğuna eklenir ve uygulama yeniden açıldığında, odaklandığında veya açıkken yaklaşık dakikada bir eşitlenir. Yeni kelimeler filtresi henüz çalışılmamış ek kartları gösterir; günlük plan yeni ChatGPT kartlarına öncelik verir. Katalog herkes için ortak eğitim kelimelerini içerir, öğrenme kayıtları kullanıcıya özeldir. Tarayıcıların kataloğa ekleme yetkisi yoktur.

Yetkili ChatGPT Supabase bağlantısıyla `select public.deutschakademie_add_card(p_word, p_meaning, p_explanation, p_syn, p_coll, p_example);` işlevini çağır. Argümanlar metin olmalı: Almanca sözlük biçimi (isimlerde artikel), Türkçe anlam, basit Almanca açıklama, eş anlamlılar, kolokasyon, Almanca örnek ve Türkçe çeviri. SQL değerlerini güvenli biçimde kaçışla. Fonksiyon aynı sözcüğün tekrar eklenmesini engeller ve id ile added değerini döndürür. Kelime eklemek için GitHub sürüm dağıtımı gerekmez.


## v6
- FSRS-6 default weights, target recall 90%, 10-minute relearning; existing histories/intervals retained, memory estimates initialized on the next review.
- Six quiz types: choice, writing, listening (browser German speech synthesis), article, cloze and collocation. Cloze/collocation only use cards with an exact matching expression.
- Per-account personal cards and edits via RLS. Shared catalog remains available to everybody.
- Personalized local rules-based coach and optional copy of a report for ChatGPT; no external AI secret or paid API.
- Installable PWA. After first online load, cached shared cards and current-account progress can be studied offline. Evaluations queue on this device for idempotent sync upon reconnect. Login and new/edited personal cards require internet. Logout clears local account snapshot and requires pending evaluations to sync. Browser data deletion before syncing loses the queued evaluations. Speech availability offline depends on installed voices.
- Database migration: upgrade-v6.sql.

## v7 - Bilge Panter visual identity
- Official existing Bilge Panter logo from the VakaLab V4 brand asset (resized, not redesigned).
- Premium study-focused layout, desktop sidebar, mobile bottom navigation, light/dark theme, consistent controls, color-coded recall ratings.
- Shared and personal card counts displayed separately. No database or authentication changes.

## v8 - Mobile-first single-screen study
- Filters, language direction, shuffle and install controls moved to a separate settings sheet.
- Fixed-height viewport study surface; answer replaces the front in place with a compact word header and independent scrolling details. Rating controls use a separate one-row footer and never overlay content.
- Quiz content scrolls within the study surface; navigation and scoring remain available. No database or authentication changes.

## v9 - Bilingual examples
All 556 shared cards have two distinct German examples with Turkish translations. Format the example field as two `German = Turkish` lines separated by an empty line; use the same format for future ChatGPT catalogue additions and personal cards. Translations are italic and exactly 1pt smaller than the German examples. Existing account progress and card IDs are unchanged.
