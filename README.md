# Poznámky

Osobní Android aplikace na poznámky v Nothing stylu (Kotlin + Jetpack Compose).

## Funkce

- **Hlavní stránka** — seznam poznámek řazený podle poslední úpravy (připnuté první), vyhledávání, plovoucí `+` na novou poznámku, dlouhé podržení karty = připnout / smazat.
- **Detail poznámky** — automatické ukládání při psaní, vzadu vlevo šipka zpět, vpravo připnout a smazat.
- **Soukromé poznámky** — přetažením seznamu dolů na hlavní stránce. Odemykají se biometrií (otisk/obličej) a jsou šifrované:
  - master klíč žije v Android Keystore (hardware, nelze exportovat) a jeho použití vyžaduje biometrické ověření (`BiometricPrompt` + `CryptoObject`),
  - master klíč rozbaluje datový klíč (DEK), kterým jsou poznámky šifrované AES-256-GCM,
  - DEK je v paměti jen po dobu odemčené sekce — maže se při odchodu ze sekce i při přechodu aplikace do pozadí,
  - v soukromé sekci jsou zakázané screenshoty a náhled v přepínači aplikací (`FLAG_SECURE`),
  - pokud se na zařízení změní biometrie, systém klíč zneplatní a soukromé poznámky jsou nenávratně pryč (záměrně — nabídne se reset).
- Vše čistě lokálně, bez internetu, zálohy vypnuté (`allowBackup=false`).

## Build a instalace

Vyžaduje JDK 17 a Android SDK (cesta v `local.properties`).

```powershell
# sestavení
.\gradlew.bat assembleDebug

# instalace do telefonu přes USB (zapnuté ladění USB)
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

Nebo otevřít složku v Android Studiu a spustit tlačítkem Run.

## Poznámky k bezpečnosti

Šifrování chrání data v klidu — proti ztracenému telefonu, čtení souborů jinou aplikací, ADB a zálohám. Nechrání proti čtení paměti běžící odemčené aplikace na rootnutém zařízení.
