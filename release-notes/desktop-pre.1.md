# TimeSic Desktop 0.1.0 — pra-rilis

Ini adalah **pra-rilis TimeSic Desktop**, companion desktop Windows dan Linux yang terpisah dari aplikasi Android TimeSic 1.0.0. Aplikasi desktop belum stabil dan bukan port lengkap Android.

Cari dan putar musik dari YouTube Music. Fitur Android seperti equalizer, modul, TV, dan pemutaran lokal belum tersedia di desktop. Identitas paket dan pemasangan desktop diperbarui ke TimeSic; instalasi prarilis Mochy/Xbibz sebelumnya dapat tampil sebagai aplikasi terpisah dan pengaturan lokalnya mungkin tidak terbawa otomatis.

Pengembang: **Xbibz Official Technology ID**. TimeSic adalah fork independen Mochy Music; lihat atribusi di [README](../README.md).

## Unduh

| Berkas | Sistem |
| --- | --- |
| `TimeSic-Desktop-0.1.0-win-x64-setup.exe` | Windows 10/11 64-bit (pemasang) |
| `TimeSic-Desktop-0.1.0-linux-amd64.deb` | Debian, Ubuntu, Linux Mint 64-bit |

Windows SmartScreen mungkin menahan pemasang karena belum ditandatangani sertifikat Windows. Pilih “Informasi selengkapnya” lalu jalankan. Di Linux, pasang dengan `sudo apt install ./TimeSic-Desktop-0.1.0-linux-amd64.deb`.

## Yang diuji di GitHub Actions

- Electron dibuka di **tampilan virtual Linux (Xvfb)** dan di **runner Windows**.
- Paket `.deb` dan `.exe` dibuat setelah smoke test berhasil.
- Aplikasi Android dan desktop memiliki rilis serta identitas pemasangan terpisah.
