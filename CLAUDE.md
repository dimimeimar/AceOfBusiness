# Ace of Business: notes for Claude

Read this file first in every session. It is the shared memory between sessions for this repo.

## How to work with the owner

- The owner is Dimitris, a programming tutor who builds this app with his students Sofia Santzilio and Areti Kalogiannidou. Talk to him in Greek. Be direct and technical. Do not use em dashes.
- Do not add comments to code.
- Prefer small snippets with exact placement ("after line X add Y", "replace Z with W") over whole files. Ask for any file you have not seen instead of guessing its content.
- Work incrementally. Do only what the current request needs, and flag other problems you notice instead of fixing them silently.
- Never commit secrets: keystore files, passwords, `local.properties`. The signing keystore lives outside the repo on the owner's computer.
- Commit messages: short, in English, describing the change.

## What the app is

An Instagram-like Android app for businesses. Businesses create profiles and posts (multi-image), users follow, like, comment, rate, book appointments and search nearby. Business accounts have extra tools (own businesses, statistics, manage appointments).

- Package: `com.project.aceofbusiness`
- Language: Java, XML layouts, Material3 dark theme. minSdk 26, compileSdk and targetSdk 36.
- Backend: Supabase (Auth, PostgreSQL with RLS, Storage bucket `business-posts`, RPC functions, Edge Function `send-help-email` using Resend). Called with plain OkHttp REST requests from `SupabaseManager`, using the anon key plus the user's access token.
- Push notifications: OneSignal. Location: FusedLocationProvider, used only on the device for the "Nearby" filter. Geocoding of business addresses: Nominatim (`GeocodingManager`). Images: Glide.
- Languages: English (default), Greek, German, French, Italian, Spanish. One `strings.xml` per locale. Every new user-facing string must be added to all six files.

## Code map

- `managers/SupabaseManager`: all REST calls (auth, select, insert, update, delete, storage upload and delete, `deleteAccount`). Callbacks: `AuthCallback`, `DbCallback`, `SelectCallback`, `SimpleCallback`, `UploadCallback`.
- `managers/SessionManager` (SharedPreferences tokens), `UserManager`, `LanguageManager`, `GeocodingManager`.
- `ui/activities`: `MainActivity` (login, splash), `RegisterActivity`, `HomeActivity` (bottom navigation, hosts fragments), `PostDetailsActivity`, list activities. All extend `BaseActivity`.
- `ui/fragments`: feed, search, categories, businesses, business display, profile, statistics, appointments, create and edit business and post, help center.
- Navigation is fragment based inside `HomeActivity`. Fragments extend `BaseFragment`.
- `ProfileFragment` is the hub: own businesses, following, appointments, statistics, language, help, about, logout, delete account. There is no settings menu.
- `BusinessDisplayFragment` is both the public page and the owner page (new post and edit buttons when the viewer owns the business). The old manage and preview screens are gone.

## Design system

- Colors live only in `res/values/colors.xml` (`bg`, `surface`, `surface_high`, `outline`, `text_primary`, `text_secondary`, `text_disabled`, `accent`, `on_accent`, `danger`, `success`, `info`, `star`). No hex values in layouts or Java.
- Text styles `AppText.*` (headings use `@font/slab_semibold`, Roboto Slab with Greek). Buttons `AppButton`, `.Primary` (one per screen), `.Danger`, `.Picker`, `.Text`, `.Icon`, `AppChip`. To change padding on them use `paddingStart` and `paddingEnd`, because `paddingHorizontal` does not override a style's `paddingStart`.
- Icons are Tabler Icons (MIT) as VectorDrawables: `ic_*` and `ic_cat_NN_*`, where NN is the position in `R.array.categories`. Licences in `res/raw/third_party_licenses.txt`.
- Dialogs use `MaterialAlertDialogBuilder`, dates and times use `Pickers`, language uses `LanguageSheet`, menu rows use `item_menu_row` with `UiUtils.bindRow`.
- Category names are stored raw. Use `CategoryUtils.display` only when showing them.
- Labels are in sentence case, never all caps.
- Background art is `drawable-nodpi/city_banner.webp` (profile, business, about) and `city_full.webp` (login, register), shown with an `ImageView` and `centerCrop`.
- Business pictures use `UiUtils.loadLogo`, which draws the initial of the name when there is no photo.
- Every screen must hold at 320dp width with 140% font size. Text next to other text in a row uses `autoSizeTextType` with a fixed or weighted width, and the category grid gets its columns from `UiUtils.categoryColumns`.
- A `Spinner` that is `GONE` never calls `onItemSelected`. Set the selected object directly when a screen opens for a known item.

## Database notes (Supabase)

- Tables: `users`, `businesses`, `posts`, `post_images`, `follows`, `likes`, `ratings`, `comments`, `appointments`, `notifications`, `user_push_tokens`.
- Foreign keys use `ON DELETE CASCADE` except `users.id` and `posts.owner_id` (NO ACTION).
- RPC `public.delete_my_account()` (security definer) deletes the caller's posts, `public.users` row and `auth.users` row. The app first deletes the user's files from Storage, then calls the RPC. UI: "Delete account" button in `ProfileFragment`. Web page for the Play Console requirement: https://aob-privacy-policy.web.app/delete-account/
- Businesses store `category` (localized text, from `R.array.categories`) and `category_index` (position in that array).

## Release and Google Play state

- Distributed through Google Play closed testing (track "Closed testing - Alpha"). Current build: versionCode 3, versionName 1.2, approved and available to testers. Next build must use versionCode 4 or higher.
- Build: Android Studio, Build > Generate Signed App Bundle (AAB). Upload key alias is `mykey`. Play App Signing is on.
- Personal developer account, so production access needs at least 12 testers opted in for 14 continuous days. At the last check there were 5 testers, so more are needed.
- Play Console declarations were fixed after one rejection ("Play Console Requirements", organization account). Keep Financial features, Health apps and Government apps declared as "none". App category is Business. Sign in details contain two reviewer test accounts (regular and business), which must stay valid and must never be deleted.
- Privacy policy (6 languages) is on Firebase Hosting, project `aob-privacy-policy`, static HTML. It still needs an update: OneSignal push notifications, on-device location for Nearby, Nominatim geocoding, and deletion now being done in the app.
- Operators and contact: Sofia Santzilio and Areti Kalogiannidou, Thessaloniki, aobsupport@gmail.com.
- Do not log coordinates or tokens.

## Tester issues: fixed in code on 25 Dec 2026, need testing on real devices

1. Language selection: Google Play split the languages of the AAB. Fixed with `bundle { language { enableSplit = false } }`. It can only be verified with a build installed from Play, not from Android Studio.
2. Black photo and missing comments and likes in posts: token refresh was not saved, the session was not restored after process death, and the feed and profile overloaded the network. All addressed. Confirm with testers.
3. Layout differences: forms use `@dimen/form_side_padding`, insets include the keyboard, login and register scroll, the theme is always dark.
4. Category in another language: matching goes through `CategoryUtils` (text in any of the six languages, then `category_index`).

## Still open, needs Supabase access

- Run `supabase/2026-12-25_appointments_and_notifications.sql` once in the SQL editor. It adds `businesses.accepts_appointments`, blocks bookings on the server when it is off, and lets users delete their own notifications. Until then the app works, but the switch is not saved and clearing notifications may fail.
- `businesses.followers`, `rating_sum` and `rating_count` are written by the client of any user. Move them to database triggers and then restrict UPDATE on `businesses` to the owner.
- `users.email` should not be readable by every user. The app shows only `display_name`, except in the owner's appointment details.
- Check that `likes_count` on `posts` is maintained by a trigger. The app never writes it after creation.
- Review RLS on `notifications` and `user_push_tokens` (delete own rows is needed for logout).

## Conventions added in the robustness pass

- GET requests use a client with short timeouts and retry once. Use `deleteReturning` when the user must know if a row was really deleted, because RLS makes a blocked delete look successful.
- `SupabaseManager` callbacks always arrive on the main thread. A 401 refreshes the token once and repeats the request.
- Fragments extend `BaseFragment`: use `runOnUI()` for anything that touches views and `closeScreen()` instead of `popBackStack()`.
- Activities extend `BaseActivity`: `enableDarkEdgeToEdge()`, `applyWindowInsets(root)`, and `requiresSession()` returning false for screens before login.
- Read JSON text with `JsonUtils.string` (never `optString`, which turns null into "null"). Build businesses with `BusinessMapper`.
- Appointment days are sent with `DateUtils.toWireDay` (noon UTC) and read with `DateUtils.parseDay`. Timestamps use `DateUtils.parseTimestamp`.
- Open screens with `Screens.open` and tabs with `Screens.showRoot` (shared animations, double tap guard). Do not write fragment transactions by hand.
- Feed images reserve their height before loading: `RatioImageView` plus `ImageRatios`. New uploads carry the size in the file name (`_1440x1920.jpg`).
- `AppCache` keeps the feed and businesses in memory so returning to a screen draws immediately and then refreshes silently. It is cleared on logout and language change.
- Language uses the official per-app API through `LanguageManager` (AppCompat `setApplicationLocales`, `autoStoreLocales`, `locales_config.xml`). No selection means device language. Never wrap contexts or override `attachBaseContext`. A new language needs strings, `locales_config.xml`, a row in `LanguageSheet` and `CategoryUtils.LANGUAGES`.
- Pick images with the Photo Picker and prepare them with `ImageUtils.prepare`. Show remote images with `UiUtils.loadImage`.

## History of the project

- Started with Firebase/Firestore plus Supabase Storage, then migrated fully to Supabase (fresh start, no data kept).
- Navigation moved from Activity based to Fragment based with a persistent bottom navigation bar.
- The feed was redesigned from a list to a Pinterest style staggered grid. Posts support several images (`post_images`, carousel in `PostDetailsActivity`).
- A code quality pass moved hardcoded strings into `strings.xml` (about 324 English strings in 21 sections), fixed a duplicate string, removed string comparisons on localized text, and made all activities extend `BaseActivity`. Never use `.equals()` on localized strings for logic, use positions or indexes.
- Help Center emails are sent through the Supabase Edge Function `send-help-email` (Resend API), because the Deno runtime has no raw SMTP and credentials must not live in the APK.
- Per earlier notes, `businessId` in appointments was stored as the business name with underscores. Verify in code before relying on it.
- `APP_MAP.md` was used earlier as an architecture reference. This file replaces it as the main context for new sessions.

## Google Play: what was done, in order

1. Privacy policy: static HTML in six languages hosted on Firebase Hosting (`firebase deploy --only hosting`, content in `public/`), URL https://aob-privacy-policy.web.app/. Set in Play Console > App content > Privacy policy.
2. Store listing: short and full descriptions written, feature graphic is 1024x500 (not yet made, optional).
3. Signing: the original upload keystore password was lost, so an upload key reset was requested in Play Console > App integrity > App signing > "Request upload key reset" with a new keystore and a `upload_certificate.pem`. Never use "Change key" in App signing preferences. After the reset there is a waiting period of about two days before uploads with the new key are accepted.
4. Splash screen: Android 12+ draws the launcher icon in a circle mask, which showed the square logo. Fix: a circular logo with transparent corners at `res/drawable-nodpi/splash_logo.png` and `windowSplashScreenAnimatedIcon` pointing to `@drawable/splash_logo` in the splash theme in `res/values/themes.xml` (library `core-splashscreen` 1.0.1).
5. Data safety form: declared as collected, not shared (Supabase, OneSignal and Nominatim are treated as service providers), none ephemeral, encrypted in transit. Types: name (optional), email (required), user IDs (required), address (optional, business address), phone (optional), photos (optional), other user generated content (optional), app interactions (optional), device or other IDs (required, OneSignal). Purposes: app functionality, plus account management for email and user IDs. The user's own location for Nearby stays on the device and is not declared. Account creation uses email and password. Account deletion: in app path plus the web URL above.
6. Account deletion was implemented because Play requires it for apps with in app account creation (see Database notes).
7. targetSdk 35 was rejected by Play, so compileSdk and targetSdk are 36.
8. Sign in details (previously "App access") were set to "Yes" with two reviewer accounts, a regular user and a business account with a business and a post. This fixed the "Missing sign in details" block.
9. One rejection followed: "Play Console Requirements" (some app types can only be published by organizations). Checking and fixing the Financial features, Health apps and Government apps declarations, and confirming the category is Business, led to approval. If it happens again, check those declarations first, then use Appeal in Policy status.
10. Release AOB V2 (1.2, versionCode 3) is live on Closed testing - Alpha, one country or region.

## Testing on Google Play

- Closed testing apps do not appear in Play Store search. Testers must be on the email list (Gmail accounts), open the opt-in link (Console > Closed testing - Alpha > Testers > How testers join your test), press "Become a tester", then install from the link.
- Updates to the closed track go through review again, usually hours to a couple of days. Testers stay opted in and the 14 day clock is not reset by a new version. Do not remove testers.
- For quick checks without review, use the Internal testing track.
- Testing on Windows: Android Studio emulator with a Google Play system image (Device Manager), needs Windows Hypervisor Platform enabled. A real phone can be mirrored with scrcpy.
- Play Console still shows a "Declare your trader status" banner (EU DSA). It has not blocked anything so far. It must be completed before selling or monetizing, and it publishes the trader's name, address, email and phone on the store listing. Income from the app has tax consequences for whoever owns the developer account, which the owners should discuss with an accountant.

## Privacy policy and delete-account web pages

- Both live in a separate Firebase Hosting project (`aob-privacy-policy`), not in this repo. `index.html` is the policy (EN, EL, DE, FR, IT, ES), `delete-account/index.html` is the deletion request page (mailto button to aobsupport@gmail.com, lists deleted data, 30 day deadline).
- Update the policy before the next release so it matches reality: OneSignal push notifications, on device location for Nearby, Nominatim, in app deletion with a link to the delete-account page.

## SQL used in Supabase

```sql
create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = public, auth
as $$
declare
  uid uuid := auth.uid();
begin
  if uid is null then
    raise exception 'not authenticated';
  end if;
  delete from public.posts where owner_id = uid;
  delete from public.users where id = uid;
  delete from auth.users where id = uid;
end;
$$;

revoke all on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;
```

`SupabaseManager.deleteAccount` collects every Storage URL found in the user's businesses (all string fields), posts and `post_images`, deletes those files from the `business-posts` bucket, then calls `rpc/delete_my_account`. After success the session is cleared and the app returns to `MainActivity`. Storage files cannot be deleted from SQL because Supabase blocks direct deletes on `storage.objects`.

## Possible next steps

- Test the fixes above, bump versionCode, test on the emulator and a real phone, upload to Internal testing first, then to Closed testing.
- Grow the tester list to 12 or more people and track the 14 day period, then apply for production access.
- Update the privacy policy.
- Consider enabling R8 (`isMinifyEnabled`) and uploading the mapping file, and consider moving the Supabase URL and keys out of source code.
- The GitHub repo (https://github.com/dimimeimar/AceOfBusiness) also contains `app/google-services.json` and the Supabase anon key in source. Keep the repo private, or restrict the Firebase API key in Google Cloud Console if it becomes public.

## Ideas discussed for later

AI caption generation, analytics dashboard for owners, Q&A section, B2B networking, freemium subscription.
