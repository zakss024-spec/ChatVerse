export const RELEASE_AT = new Date("2026-12-20T09:00:00+07:00");
export const REPO = "zakss024-spec/ChatVerse"; // hanya untuk mengambil file APK terbaru

export type Hotspot = {
  id: string;
  screen: number;
  /** posisi di layar HP, 0..1 dari kiri-atas */
  at: [number, number];
  title: string;
  text: string;
};

export const SCREENS = [
  { key: "daftar", label: "Daftar chat" },
  { key: "chat", label: "Chat" },
  { key: "status", label: "Status" },
  { key: "profil", label: "Profil" },
  { key: "kunci", label: "Kunci aplikasi" },
] as const;

export const HOTSPOTS: Hotspot[] = [
  { id: "kaca", screen: 0, at: [0.5, 0.925], title: "Tab bar kaca cair",
    text: "Bar bawah memburamkan dan membiaskan isi layar di belakangnya. Gelembung penanda tab ikut tergeser mengikuti jarimu. Pembiasan penuh butuh Android 13 ke atas, blur butuh Android 12, di bawah itu tampil sebagai permukaan solid yang tetap rapi." },
  { id: "cari", screen: 0, at: [0.5, 0.215], title: "Cari ke semua chat",
    text: "Chip Cari pesan mencari kata di seluruh percakapan pribadimu sekaligus, bukan hanya di satu chat. Ketuk hasilnya untuk langsung loncat ke percakapannya." },
  { id: "badge", screen: 0, at: [0.89, 0.325], title: "Belum dibaca dan sematan",
    text: "Lencana hijau menghitung pesan yang belum kamu buka. Chat penting bisa disematkan di atas, dan chip Belum dibaca menyaring daftar jadi yang perlu dibalas saja." },
  { id: "timer", screen: 1, at: [0.707, 0.102], title: "Pesan hilang sendiri",
    text: "Ikon jam di header chat pribadi mengatur pesan terhapus otomatis setelah 24 jam, 7 hari, atau 90 hari. Pesan yang sudah lewat dihapus permanen dari server. Bawaannya mati, dan hanya berlaku untuk pesan sesudah kamu menyalakannya." },
  { id: "centang", screen: 1, at: [0.915, 0.444], title: "Centang biru",
    text: "Satu centang berarti terkirim, dua abu-abu berarti sampai, dua biru berarti sudah dibuka. Tanda dibaca dicatat saat kamu membuka percakapan, tanpa harus membalas." },
  { id: "ketik", screen: 1, at: [0.14, 0.925], title: "Kolom ketik dan lampiran",
    text: "Tombol plus membuka baki lampiran: foto, suara, stiker, dan Jadwalkan untuk mengirim pesan teks di waktu yang kamu pilih. Tahan tombol mikrofon untuk voice note dengan gelombang suara." },
  { id: "musik", screen: 2, at: [0.5, 0.82], title: "Status bermusik",
    text: "Pasang musik di statusmu: pilih dari lagu bawaan atau file musik di HP, lalu tentukan sendiri potongan 15 detiknya. Penonton mendengar potongan itu berulang selama status diputar." },
  { id: "cincin", screen: 3, at: [0.74, 0.22], title: "Profil layar penuh",
    text: "Ketuk nama seseorang untuk membuka profilnya: foto besar dengan latar buram dari fotonya sendiri, ID, dan tombol Pesan, Salin ID, serta Simpan ke kontak." },
  { id: "id", screen: 3, at: [0.15, 0.495], title: "Masuk tanpa nomor HP",
    text: "Akun hanya butuh username dan password. Kamu tidak perlu membagikan nomor ke orang yang baru dikenal. Teman menemukanmu lewat ID yang tampil di profil." },
  { id: "sidik", screen: 4, at: [0.5, 0.56], title: "Kunci aplikasi",
    text: "Nyalakan di Pengaturan: ChatVerse meminta sidik jari atau PIN perangkat saat dibuka lagi. Ada masa tenggang singkat supaya tidak terkunci saat kamu hanya berpindah aplikasi sebentar. Butuh Android 10 ke atas." },
];

export const STORY = [
  { n: "01", title: "Daftar chat", body: "Pesan baru di atas, yang penting disematkan, yang belum dibaca punya lencana. Satu ketukan dari kolom cari ke seluruh riwayatmu." },
  { n: "02", title: "Percakapan", body: "Bubble dikelompokkan per pengirim, centang berubah biru saat dibaca, dan layar turun sendiri ke pesan yang baru kamu kirim." },
  { n: "03", title: "Status", body: "Foto atau video maksimal 20 MB, dengan musik pilihanmu di belakangnya. Penonton melihatnya dari layar penuh." },
  { n: "04", title: "Profil", body: "Layar penuh, bukan kartu kecil. Tombol aksinya kaca, dan latar buramnya diambil dari foto orangnya." },
  { n: "05", title: "Kunci", body: "Sidik jari atau PIN sebelum siapa pun melihat isi chatmu, kalau kamu menyalakannya." },
];

export const MARQUEE = [
  "Tanpa nomor HP", "Kaca cair", "Status bermusik", "Pesan hilang sendiri", "Panggilan video berefek",
  "Siaran langsung", "Kunci aplikasi", "Pesan terjadwal", "Pesan berbintang", "Cari ke semua chat",
  "Balas dari notifikasi", "Nada dering pilihan",
];

export const FEATURES: { n: string; title: string; line: string; detail: string; since: string }[] = [
  { n: "01", title: "Daftar dengan username", line: "Tanpa nomor HP, tanpa SMS.", since: "",
    detail: "Username 3 sampai 30 karakter (huruf, angka, titik, garis bawah) dan password 8 sampai 128 karakter. Setiap akun mendapat ID yang bisa dibagikan ke teman." },
  { n: "02", title: "Chat pribadi dan grup", line: "Bubble, jam, pemisah hari, balas dengan kutipan.", since: "",
    detail: "Setiap pesan menampilkan jam kirim dan percakapan dipisah per hari. Geser pesan untuk membalas dengan kutipan, tahan untuk membuka aksi cepat dengan getar halus. Grup punya header sendiri dan nama pengirim berwarna." },
  { n: "03", title: "Centang biru", line: "Terkirim, sampai, dibaca.", since: "0.9.3",
    detail: "Pesan yang sudah kamu baca langsung ditandai dibaca, tanpa harus dibalas dulu." },
  { n: "04", title: "Foto, voice note, stiker", line: "24 stiker bawaan, buat sendiri dari fotomu.", since: "0.5",
    detail: "Foto tampil langsung di chat. Voice note direkam dengan menahan mikrofon, bisa dikirim atau dibuang, dan diputar dengan gelombang suara. Stiker dari teman bisa disimpan ke koleksimu dengan menekannya lama." },
  { n: "05", title: "Tab bar dan tombol kaca cair", line: "Memburamkan, membiaskan, bisa digeser.", since: "0.4",
    detail: "Navbar dan tombol memakai efek kaca. Di Android 12 ke bawah tampilannya menyesuaikan." },
  { n: "06", title: "Status bermusik", line: "Foto atau video, plus lagu 15 detik pilihanmu.", since: "0.9.3",
    detail: "Pilih lagu bawaan atau file dari HP-mu, cari lewat kolom cari, dengarkan dulu, lalu geser potongan 15 detik yang kamu mau." },
  { n: "07", title: "Panggilan video berefek", line: "Kaburkan latar atau ganti dengan fotomu.", since: "0.7",
    detail: "Saat panggilan video, tombol Efek mengaburkan latar belakang atau menggantinya dengan warna polos atau fotomu. Berguna kalau kamu menelepon dari tempat yang berantakan." },
  { n: "08", title: "Siaran langsung", line: "Penonton bisa komentar dan kirim like.", since: "0.7",
    detail: "Mulai siaran dari tab Pembaruan. Penonton menonton dari dalam aplikasi, menulis komentar, dan mengirim like selagi kamu siaran." },
  { n: "09", title: "Kunci aplikasi", line: "Sidik jari atau PIN.", since: "0.9.3",
    detail: "Dibuka lewat Pengaturan. Setelah aplikasi ditinggalkan lebih dari sekitar 20 detik, ia terkunci lagi. Butuh Android 10 ke atas." },
  { n: "10", title: "Pesan terjadwal", line: "Tulis sekarang, terkirim nanti.", since: "0.9.3",
    detail: "Dari baki lampiran, pilih Jadwalkan, tentukan waktunya, dan pesan teks terkirim sendiri di chat pribadi. Pesan yang menunggu bisa dibatalkan." },
  { n: "11", title: "Pesan berbintang", line: "Simpan pesan penting di satu tempat.", since: "0.9.3",
    detail: "Bintangi pesan lewat menu tahan lama, lalu lihat semuanya di Pengaturan, Pesan berbintang." },
  { n: "12", title: "Cari ke semua chat", line: "Satu kata, seluruh riwayat.", since: "0.9.3",
    detail: "Chip Cari pesan di daftar chat mencari di semua percakapan pribadi. Pencarian di dalam satu chat tetap ada lewat ikon kaca pembesar di header." },
  { n: "13", title: "Pesan hilang sendiri", line: "24 jam, 7 hari, atau 90 hari.", since: "0.9.4",
    detail: "Bawaannya mati. Setelah dinyalakan, pesan yang lebih tua dari batas waktu dihapus permanen dan tidak bisa dipulihkan." },
  { n: "14", title: "Tema chat", line: "Warna dan wallpaper satu paket, termasuk mode Terang.", since: "0.9.1",
    detail: "Satu pilihan mengatur warna bubble, aksen, dan wallpaper sekaligus, supaya tampilannya selalu serasi." },
  { n: "15", title: "Kontak dan profil", line: "Simpan teman, beri nama sendiri.", since: "0.9.0",
    detail: "Simpan seseorang ke kontak dan ubah namanya sesuai panggilanmu. Profilnya terbuka layar penuh." },
  { n: "16", title: "Pengumuman dari admin", line: "Kabar penting muncul di dalam aplikasi.", since: "0.8",
    detail: "Admin bisa mengirim pengumuman yang tampil di dalam aplikasi, jadi tidak ada yang terlewat." },
  { n: "17", title: "Pembaruan dari dalam aplikasi", line: "Daftar perubahan lalu pasang.", since: "",
    detail: "Saat ada versi baru, aplikasi menampilkan bagian What's New dan kamu bisa memasangnya langsung dari sana." },
  { n: "18", title: "APK yang ringan", line: "Sekitar 76 MB.", since: "0.9.4",
    detail: "Sejak 0.9.4 versi emulator tidak lagi ikut dibungkus, jadi ukuran turun dari sekitar 144 MB menjadi sekitar 76 MB. HP Android biasa tidak terpengaruh." },
  { n: "19", title: "Balas dari notifikasi", line: "Jawab tanpa membuka aplikasi.", since: "1.0.2",
    detail: "Notifikasi menampilkan isi pesan. Tekan Balas, ketik, kirim. Saat aplikasi sedang terbuka, notifikasi tidak muncul." },
  { n: "20", title: "Nada dering pilihan", line: "Lima bawaan, atau file dari HP.", since: "1.0.2",
    detail: "Di Pengaturan, Notifikasi, pilih nada untuk telepon dan untuk pesan secara terpisah. Bawaannya Asek, Awas ombak, Your phone, Klontar, dan Fahh; kamu juga bisa memilih file audio sendiri." },
  { n: "21", title: "Update kecil otomatis", line: "Patch kecil terpasang sendiri lewat Wi-Fi.", since: "1.0.3",
    detail: "Hanya untuk update yang naik di angka terakhir, dan hanya Android 12 ke atas. Tidak berjalan saat aplikasi terbuka atau sedang ada panggilan. Kalau Android meminta konfirmasi, muncul notifikasi untuk diketuk. Bisa dimatikan di Pengaturan." },
  { n: "22", title: "Atur keburaman kaca", line: "Dua slider untuk Liquid Glass.", since: "1.0.4",
    detail: "Di Pengaturan, Mode tampilan, saat Liquid Glass aktif: Keburaman mengatur blur dari 0 sampai 200 persen, Kerealistisan menambah pembiasan tepi, kejernihan, dan kilau. Bawaannya tidak mengubah tampilan, dan ada tombol untuk mengembalikannya." },
];

export const APP_VERSION = "1.0.4";

export const LOG: { v: string; title: string; items: string[] }[] = [
  { v: "1.0.4", title: "Atur kaca sendiri", items: ["Slider Keburaman untuk mengatur seberapa buram kaca", "Slider Kerealistisan menambah pembiasan di tepi kaca, membuat kaca lebih bening, dan menajamkan kilau", "Tombol Kembalikan ke bawaan"] },
  { v: "1.0.3", title: "Update kecil otomatis", items: ["Pembaruan kecil, misalnya 1.0.3 ke 1.0.4, bisa terpasang sendiri di latar belakang lewat Wi-Fi; bisa dimatikan di Pengaturan", "Rilis besar tetap muncul sebagai dialog update", "Fitur yang bermasalah (panggilan, live, pesan terjadwal) bisa dimatikan sementara dari server tanpa update aplikasi", "Dering panggilan lewat notifikasi memakai nada pilihanmu"] },
  { v: "1.0.2", title: "Notifikasi dan nada dering", items: ["Notifikasi menampilkan isi pesan dan bisa dibalas langsung dari bayangan notifikasi", "Nada dering telepon dan nada notifikasi bisa dipilih: Asek, Awas ombak, Your phone, Klontar, Fahh, atau file dari HP", "Panggilan masuk berdering di aplikasi dan di notifikasi", "Nama kontak tersimpan tampil di notifikasi", "Perbaikan aplikasi macet saat menutup panggilan atau siaran langsung", "Kolom komentar dan tombol suka di siaran langsung tidak lagi terpotong"] },
  { v: "1.0.0", title: "Kaca baru dan kontak", items: ["Liquid Glass dibuat ulang dengan library open source; tab bar bisa digeser, gelembung kaca lebih tebal", "Tepi kaca tanpa pinggiran pelangi", "Kontak baru: tambah lewat nomor ID, beri nama, lalu mulai chat; pencarian chat hanya di kontak tersimpan", "Pengaturan bergaya iOS dengan baris berkelompok", "Mode Standar tanpa efek kaca sama sekali", "Beberapa crash di mode Liquid Glass diperbaiki, laporan crash lebih rinci"] },
  { v: "0.9.4", title: "Lebih ringan, bisa menghilang", items: ["APK turun dari sekitar 144 MB ke sekitar 76 MB", "Pesan hilang sendiri di chat pribadi", "Tab bar kaca melayang dengan pil kaca di tab aktif"] },
  { v: "0.9.3", title: "Profil baru dan keamanan", items: ["Profil layar penuh dengan tombol kaca", "Kunci aplikasi dengan sidik jari atau PIN", "Pesan berbintang, terjadwal, dan pencarian lintas chat", "Pemilih musik status yang baru", "Centang biru dan layar turun sendiri setelah kirim"] },
  { v: "0.9.2", title: "Wordmark dan pembiasan", items: ["Wordmark login: acak, merenggang, lalu terkunci dengan glitch", "Pembiasan kaca berbasis bentuk (SDF)"] },
  { v: "0.9.1", title: "Tema chat", items: ["Tema chat dan mode Terang", "Kolom ketik berbentuk kapsul dan baki lampiran"] },
  { v: "0.9.0", title: "Neon Night", items: ["Tema Neon Night", "ID akun mulai dari 62001", "Daftar kontak"] },
  { v: "0.8.0", title: "Pengumuman", items: ["Pengumuman dan panel admin"] },
  { v: "0.7.0", title: "Panggilan dan siaran", items: ["Tombol kaca", "Efek latar saat panggilan video", "Siaran langsung", "Musik di login dan status"] },
  { v: "0.5.0", title: "Tata letak ala WhatsApp iOS", items: ["Stiker dan voice note", "Logo baru", "Tab bar kaca"] },
];

export const STEPS = [
  { t: "Tunggu hitung mundur selesai", d: "Tombol unduh terbuka sendiri pada 20 Desember 2026 pukul 09.00 WIB. Tidak perlu memuat ulang halaman." },
  { t: "Buka file yang terunduh", d: "Biasanya ada di notifikasi unduhan atau folder Download." },
  { t: "Izinkan pemasangan", d: "ChatVerse dibagikan sebagai APK, bukan lewat toko aplikasi. Kalau Android bertanya, aktifkan Izinkan dari sumber ini untuk browser atau pengelola file yang kamu pakai." },
  { t: "Pasang, buka, daftar", d: "Cukup username dan password." },
];

export const FAQ: { q: string; a: string }[] = [
  { q: "Perlu nomor HP untuk mendaftar?", a: "Tidak. Pendaftaran hanya memakai username dan password." },
  { q: "Kenapa berupa APK?", a: "Untuk saat ini ChatVerse dibagikan langsung lewat situs ini. Karena itu Android meminta izin pemasangan dari sumber luar, dan pembaruan datang lewat fitur update di dalam aplikasi." },
  { q: "Bagaimana cara memperbarui?", a: "Tidak perlu mengunduh ulang. Aplikasi menampilkan kotak pembaruan lengkap dengan daftar perubahan, lalu kamu bisa memasangnya dari sana." },
  { q: "Bisa dipakai di iPhone?", a: "Belum. ChatVerse dibuat khusus untuk Android 8.0 ke atas." },
  { q: "Kapan tombol unduh aktif?", a: "Tepat saat hitung mundur mencapai nol, 20 Desember 2026 pukul 09.00 WIB." },
  { q: "Kenapa efek kacanya beda di HP-ku?", a: "Pembiasan penuh butuh Android 13 ke atas dan blur butuh Android 12 ke atas. Di Android 8 sampai 11 aplikasi memakai permukaan solid yang tetap rapi." },
  { q: "Apakah pesan hilang sendiri menghapus di semua perangkat?", a: "Pesan dihapus dari server, jadi hilang untuk kedua pihak. Fitur ini bawaannya mati, hanya ada di chat pribadi, dan tidak bisa dipulihkan setelah terhapus." },
  { q: "Pesan terjadwal bisa untuk foto atau grup?", a: "Belum. Saat ini hanya pesan teks di chat pribadi." },
];

export type PageKey = "beranda" | "fitur" | "keamanan" | "kaca" | "panduan" | "catatan" | "bantuan" | "unduh" | "tentang";
export const PAGES: { key: PageKey; path: string; label: string; line: string; group: string; icon: string; dock?: boolean }[] = [
  { key: "beranda", path: "/", label: "Beranda", line: "HP 3D dan ringkasan", group: "Jelajah", icon: "M3 11l9-8 9 8M5 10v10h5v-6h4v6h5V10" },
  { key: "fitur", path: "/fitur", label: "Fitur", line: "18 fitur, bisa dicari", group: "Jelajah", icon: "M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z", dock: true },
  { key: "keamanan", path: "/keamanan", label: "Keamanan", line: "Akun, kunci, pesan hilang", group: "Jelajah", icon: "M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z", dock: true },
  { key: "kaca", path: "/kaca", label: "Lab kaca", line: "Lensa kaca yang bisa diatur", group: "Jelajah", icon: "M12 4a8 8 0 1 0 0 16 8 8 0 0 0 0-16zM8 12a4 4 0 0 1 4-4" },
  { key: "panduan", path: "/panduan", label: "Panduan", line: "Cara pasang dan cara pakai", group: "Pelajari", icon: "M4 5a2 2 0 0 1 2-2h13v16H6a2 2 0 0 0-2 2zM4 21V5M9 7h6", dock: true },
  { key: "catatan", path: "/catatan", label: "Catatan rilis", line: "Dari 0.5 sampai 1.0.0", group: "Pelajari", icon: "M5 6h14M5 12h14M5 18h9" },
  { key: "bantuan", path: "/bantuan", label: "Bantuan", line: "Tanya jawab yang bisa dicari", group: "Pelajari", icon: "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20zM9.5 9a2.5 2.5 0 1 1 3.5 2.3c-.7.4-1 1-1 1.7M12 17h.01" },
  { key: "unduh", path: "/unduh", label: "Unduh", line: "Hitung mundur, cek perangkat", group: "Ikut serta", icon: "M12 3v12M7 10l5 5 5-5M5 21h14" },
  { key: "tentang", path: "/tentang", label: "Tentang", line: "Bahan dan kredit", group: "Ikut serta", icon: "M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20zM12 11v6M12 7h.01" },
];

export const CATS = ["Akun", "Pesan", "Status", "Panggilan", "Keamanan", "Tampilan", "Aplikasi"] as const;
/** kategori, layar HP yang ditunjukkan, dan titik penjelasan untuk tiap fitur */
export const FEATURE_META: Record<string, { c: (typeof CATS)[number]; screen: number; hs?: string }> = {
  "01": { c: "Akun", screen: 3, hs: "id" }, "02": { c: "Pesan", screen: 1 }, "03": { c: "Pesan", screen: 1, hs: "centang" },
  "04": { c: "Pesan", screen: 1, hs: "ketik" }, "05": { c: "Tampilan", screen: 0, hs: "kaca" }, "06": { c: "Status", screen: 2, hs: "musik" },
  "07": { c: "Panggilan", screen: 1 }, "08": { c: "Status", screen: 2 }, "09": { c: "Keamanan", screen: 4, hs: "sidik" },
  "10": { c: "Pesan", screen: 1, hs: "ketik" }, "11": { c: "Pesan", screen: 1 }, "12": { c: "Pesan", screen: 0, hs: "cari" },
  "13": { c: "Keamanan", screen: 1, hs: "timer" }, "14": { c: "Tampilan", screen: 0 }, "15": { c: "Akun", screen: 3, hs: "cincin" },
  "16": { c: "Akun", screen: 0 }, "17": { c: "Aplikasi", screen: 0 }, "18": { c: "Aplikasi", screen: 0 },
};

const FAQ_CATS = ["Akun", "Pemasangan", "Pemasangan", "Perangkat", "Pemasangan", "Perangkat", "Keamanan", "Pesan"];
export const FAQ_ALL: { q: string; a: string; c: string }[] = [
  ...FAQ.map((f, i) => ({ ...f, c: FAQ_CATS[i] })),
  { c: "Perangkat", q: "Android versi berapa yang didukung?", a: "Android 8.0 ke atas. Kunci aplikasi butuh Android 10, blur kaca butuh Android 12, dan pembiasan penuh butuh Android 13." },
  { c: "Pemasangan", q: "Berapa ukuran APK-nya?", a: "Sekitar 76 MB sejak 0.9.4. Sebelumnya sekitar 144 MB karena versi emulator ikut dibungkus." },
  { c: "Pesan", q: "Pesan terjadwal bisa dibatalkan?", a: "Bisa. Selama pesannya masih menunggu waktu kirim, kamu dapat membatalkannya." },
  { c: "Keamanan", q: "Apakah ChatVerse memakai enkripsi ujung ke ujung?", a: "Situs ini tidak mengklaim itu. Pesan disimpan di server agar bisa tersinkron dan agar fitur pesan hilang sendiri bisa menghapusnya. Jangan kirim sesuatu yang tidak boleh sampai ke server mana pun." },
  { c: "Akun", q: "Bagaimana teman menemukanku?", a: "Lewat ID akun yang tampil di profilmu. ID bisa disalin dari layar profil." },
  { c: "Keamanan", q: "Kunci aplikasi memakai apa?", a: "Sidik jari atau PIN perangkat. Butuh Android 10 ke atas, dan ada masa tenggang sekitar 20 detik supaya tidak terkunci saat kamu hanya berpindah aplikasi sebentar." },
  { c: "Panggilan", q: "Apa saja efek panggilan video?", a: "Kaburkan latar belakang, ganti dengan warna polos, atau ganti dengan fotomu. Tombolnya bernama Efek, di layar panggilan." },
  { c: "Status", q: "Berapa lama musik di status?", a: "Potongannya 15 detik, dan kamu menentukan sendiri bagian lagunya. Penonton mendengarnya berulang selama status diputar." },
];

export const MILESTONES = [
  { v: "0.5", t: "Tata letak ala WhatsApp iOS, stiker, voice note" }, { v: "0.7", t: "Panggilan berefek dan siaran langsung" },
  { v: "0.8", t: "Pengumuman dari admin" }, { v: "0.9", t: "Neon Night, tema chat, profil layar penuh" },
];
