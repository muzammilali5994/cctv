# CCTV Live — Hikvision camera on Chromecast with Google TV

Ek simple Android TV app: Hikvision IP camera / NVR ka live RTSP view full screen dikhati hai.
Koi ads nahi, koi login nahi, aur koi cloud nahi; app seedha aap ke camera se connect hoti hai.

## Features
- Full screen live view (low-latency buffer)
- Connection toote to khud reconnect karti hai (picture ruk jaye to bhi 20 second mein dobara connect)
- TV/Chromecast on hote hi khud start (auto-start)
- NVR ke multiple channels: remote ke Upar/Neeche ya Left/Right se camera badlein
- Main (HD) ya Sub (fast) stream
- RTSP over TCP (stable), ya apna custom RTSP URL

## Remote controls
| Button | Kaam |
|---|---|
| OK (lamba dabayein) | Settings |
| OK (chhota) | Camera ka naam / info |
| Upar / Neeche / Left / Right | Agla / pichla camera |
| Back | App band |

## 1. APK banana (dono mein se koi ek tareeqa)

### A) GitHub se (bina kuch install kiye, free)
1. github.com par account banayein → **New repository** (private bhi chalega).
2. Is folder ki saari files upload karein ("uploading an existing file" → poora folder drag karein,
   `.github` folder bhi zaroor upload karein).
3. Repository mein **Actions** tab kholein → "Build APK" chalne lagega (3-5 minute).
4. Mukammal hone par run kholein → neeche **Artifacts** → `CCTVLive-apk` download karein → zip kholein → `app-release.apk`.

### B) Android Studio se (laptop par)
1. Android Studio install karein → **Open** → yeh `CCTVLive` folder select karein.
2. Sync mukammal hone dein → menu **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
3. APK yahan milegi: `app/build/outputs/apk/debug/app-debug.apk`

## 2. Chromecast par install karna (laptop se, ADB)
1. Chromecast: **Settings → System → About** → "Android TV OS build" par 7 dafa click karein (Developer mode on).
2. **Settings → System → Developer options** → **USB debugging** ON, phir **Wireless debugging** ON.
3. Wireless debugging → **Pair device with pairing code**: screen par IP:port aur 6-digit code aayega.
4. Laptop par (Android platform-tools / adb install ho):
   ```
   adb pair 192.168.1.50:37xxx        (pairing wala IP:port, phir code daalein)
   adb connect 192.168.1.50:5xxxx     (Wireless debugging screen par likha IP:port)
   adb install -r app-release.apk
   ```
5. Auto-start ki ijazat (Android 14 par zaroori, sirf ek dafa):
   ```
   adb shell appops set com.cctv.cameraview SYSTEM_ALERT_WINDOW allow
   ```

Bina laptop ke: phone par "Send Files to TV" app ya Chromecast par "Downloader" app se bhi APK install ho sakti hai.

## 3. Pehli dafa settings
App kholte hi Settings aayengi:
- **IP**: camera ka IP (e.g. `192.168.1.64`); NVR ho to NVR ka IP
- **Port**: `554`
- **Username / Password**: camera ka (aksar `admin`)
- **Channels**: single camera ke liye `1`; NVR ke liye `1,2,3,4`
- **Stream**: picture atakti ho to **Sub** select karein

App yeh URL banati hai: `rtsp://user:pass@IP:554/Streaming/Channels/101` (101 = channel 1 main, 102 = sub).

## Masla ho to
- **Picture nahi aati**: VLC (laptop) mein upar wala URL chala kar dekhein. Wahan bhi na chale to camera mein
  *Configuration → Network → Advanced → Integration Protocol / RTSP Authentication* check karein (`digest/basic`).
- **H.265 camera / hari ya kali screen**: camera settings mein Video Encoding **H.264** kar dein.
- **Atak atak kar chalti hai**: Sub stream select karein, ya TCP option on rakhein.
- **Auto-start nahi hoti**: upar wali `appops` command dobara chalayein, aur Settings mein auto-start ka tick check karein.
