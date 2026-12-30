// Membuat resources/acak.json: ratusan catatan acak beserta hasil mesin.js dari desain, untuk dicocokkan dengan hitungan Kotlin.
// Tanpa penyamaan milik transaksi dan tanpa waktu hitung, karena di dua hal itu Kotlin memang sengaja berbeda.
// Jalankan: node buat-acak.mjs
process.env.TZ = 'Asia/Jakarta';
import fs from 'node:fs';
const sumber = fs.readFileSync(new URL('../../../../desain-final/sumber/mesin.js', import.meta.url), 'utf8');
const M = new Function(sumber + '\nreturn { AKUN, KEL, saldo, tercatat, selisih, jumlahSaldo, takTercatat, keluar, kodeBulan, samaHari, waktu };')();

let benih = 20261229; // selalu sama, supaya berkasnya tidak berubah tiap dijalankan
const acak = (n) => { benih = (benih + 0x6d2b79f5) | 0; let t = Math.imul(benih ^ (benih >>> 15), 1 | benih); t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t; return Math.floor(((t ^ (t >>> 14)) >>> 0) / 4294967296 * n); };
const pilih = (a) => a[acak(a.length)], akun = M.AKUN.map((a) => a[0]), kel = M.KEL.map((k) => k[0]).filter((k) => k !== 'admin' && k !== 'belum');

const kasus = [];
for (let i = 0; i < 400; i++) {
  // Sepertiga kasus memakai waktu yang sangat rapat, supaya jam yang sama persis juga teruji.
  const awal = M.waktu(11 + acak(2), 1 + acak(28), acak(24), acak(60)), langkah = [1, 60000, 11 * 3600000][i % 3], t = () => awal + acak(i % 3 ? 60 : 6) * langkah;
  const dekat = akun.slice(acak(3), 4 + acak(3)).slice(0, 1 + acak(3)), jumlah = 2 + acak(18), id = Array.from({ length: jumlah }, (_, k) => k + 1).sort(() => acak(3) - 1), d = { tx: [], sama: [], ingat: {}, seq: jumlah };
  for (const n of id) {
    if (acak(3) === 0) { d.sama.push({ id: n, akun: pilih(dekat), t: t(), angka: acak(50) * 10000 + acak(1000) }); continue; }
    const jenis = pilih(['belanja', 'belanja', 'transfer', 'pindah', 'masuk']), a = pilih(acak(4) ? dekat : akun);
    d.tx.push({ id: n, t: t(), akun: a, n: 1 + acak(400000), jenis, status: pilih(['Selesai', 'Selesai', 'Selesai', 'Menunggu', 'Dibatalkan']), ke: jenis === 'pindah' ? pilih(akun.filter((q) => q !== a)) : null, admin: jenis !== 'masuk' && acak(3) === 0 ? 500 * (1 + acak(13)) : 0, kel: acak(2) ? pilih(kel) : null, kelTebak: acak(3) ? null : pilih(kel), toko: '', ref: [] });
  }
  const bulan = [...new Set([...d.tx, ...d.sama].map((q) => M.kodeBulan(q.t)))], hari = pilih([...d.tx, ...d.sama]).t, g = M.keluar(d, (q) => M.samaHari(q, hari));
  kasus.push({
    tx: d.tx.map((x) => [x.id, x.t, x.akun, x.n, x.jenis, x.status, x.ke, x.admin, x.kel, x.kelTebak]), sama: d.sama.map((s) => [s.id, s.akun, s.t, s.angka]),
    saldo: Object.fromEntries(akun.map((a) => [a, M.saldo(d, a)])), jumlah: M.jumlahSaldo(d), selisih: d.sama.map((s) => [s.id, M.tercatat(d, s.akun, s), M.selisih(d, s)]),
    bulan: bulan.map((b) => { const k = M.keluar(d, (q) => M.kodeBulan(q) === b); return [b, M.takTercatat(d, b), k.total, Object.fromEntries(Object.entries(k.k).filter(([, v]) => v.isi.length).map(([n, v]) => [n, [v.n, v.isi.map((x) => x.id)]]))]; }), hari: [hari, g.total],
  });
}
fs.mkdirSync(new URL('./resources/', import.meta.url), { recursive: true });
fs.writeFileSync(new URL('./resources/acak.json', import.meta.url), JSON.stringify({ zona: 'Asia/Jakarta', kasus }).replaceAll('},{"tx"', '},\n{"tx"') + '\n');
console.log(kasus.length, 'kasus,', kasus.reduce((a, k) => a + k.tx.length, 0), 'transaksi,', kasus.reduce((a, k) => a + k.sama.length, 0), 'penyamaan');
