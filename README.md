# Waqtime

A small, free, ad-free prayer times app for Bangladesh and beyond.

**Status:** early development. The first goal is accurate prayer times that match the
Islamic Foundation Bangladesh (IFB) conventions, plus Sahri and Iftar times, a Qibla
compass and a Hijri calendar.

## Download

Latest test APK: see the [Releases page](../../releases/latest).
Builds are signed with the Waqtime release key (kept as an encrypted GitHub secret), so newer builds update older ones in place. Builds up to number 20 used a public test key and must be uninstalled first.

## Credits and licence

Waqtime is built on **[Al-Azan](https://github.com/meypod/al-azan-compose)** by meypod and
contributors, and uses the [Adhan](https://github.com/batoulapps/adhan-kotlin) calculation
library (MIT). The project is licensed under **AGPL-3.0**; see `LICENSE`. Al-Azan's original
copyright notices and third-party licences are kept in this repository.

## Data credits

- Bangladesh division, district and upazila names and coordinates: [bangladesh-geocode](https://github.com/nuhil/bangladesh-geocode) by Nuhil Mehdy (MIT). Licence text in `third_party/`.
- Official Ramadan 2026 Islamic Foundation Bangladesh timetable figures are used only as a test reference to calibrate the Bangladesh profile; they are not shipped in the app.
