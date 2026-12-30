package id.pribadi.catatuang.rupa

/** Paling banyak gelombang sekaligus. Angkanya juga dipakai di shader. */
internal const val GELOMBANG_MAKS = 5

/**
 * Medan air, rumus yang sama dengan air.js. Dipakai lembaran DAN kaca, jadi garis di keduanya selalu cocok.
 * Nilai tiap titik = jarak ke pusat dikurangi dorongan gelombang; garis = titik-titik yang nilainya sama.
 * Semua koordinat dalam satuan desain (lebar layar 412).
 */
private const val MEDAN = """
uniform float4 pusat;              // x, y, jangkau, jarak ke sudut terjauh
uniform float4 muka;               // tepi atas, fase, lengkung, ombak belakang yang menyusul
uniform float4 gel[10];            // tiap gelombang dua: (x, y, jari, 1/lebar) dan (kuat, -, -, -)
uniform float4 atur;               // jumlah gelombang, px per satuan, tingkat hemat, terasKuat
uniform float3 kuat;               // pekatnya tiga pita
layout(color) uniform half4 warnaPanel;
layout(color) uniform half4 warnaTeras;
layout(color) uniform half4 warnaPita;
layout(color) uniform half4 warnaBibir;

const float3 PITA = float3(11.0, 5.0, 1.15);

// x = dorongan, yz = kemiringannya
float3 dorong(float2 p) {
    float3 o = float3(0.0);
    if (atur.x < 0.5) return o;
    for (int i = 0; i < 5; i++) {
        float4 g = gel[2 * i];
        float a = gel[2 * i + 1].x;
        if (a != 0.0) {
            float2 d = p - g.xy;
            float j = length(d);
            float u = (j - g.z) * g.w;
            if (abs(u) < 2.65) {
                float e = a * exp(-u * u);
                float c = cos(2.2 * u);
                o.x += e * c;
                o.yz -= (e * (2.0 * u * c + 2.2 * sin(2.2 * u)) * g.w / max(j, 1.0)) * d;
            }
        }
    }
    return o;
}

float goyang(float x) {
    float u = (x - 206.0) / 206.0;
    float n = muka.z;
    if (atur.x > 0.5) n += dorong(float2(x, muka.x)).x * 0.6;
    return n * max(0.0, 1.0 - u * u);
}

// Tepi atas dari letak lembarannya, ke bawah positif.
float ombakDepan(float x) {
    return 7.0 * sin(0.0228757 * x + 0.5 + muka.y) + 2.45 * sin(0.0350760 * x + 1.0 + 2.0 * muka.y) - 3.0;
}

float3 luasPita(float a) {
    float k = floor(a / 24.0);
    return PITA * k + min(float3(a - 24.0 * k), PITA);
}

// Seberapa tertutup satu px oleh tiap pita. s = lebar satu px di medan, jadi garis yang dirapatkan lensa tetap halus.
half3 garis(float f, float s) {
    if (f < 4.0) return half3(0.0);
    float lingkar = f - 3.0 + mod(25.0 - f, 24.0);
    float ada = clamp((pusat.z - lingkar) * 0.2, 0.0, 1.0);
    if (ada <= 0.0) return half3(0.0);
    float a = 22.0 - f;
    s = max(s, 0.01);
    return half3(ada * (luasPita(a + 0.5 * s) - luasPita(a - 0.5 * s)) / s);
}

half3 bergaris(half3 b, half3 g) {
    b = mix(b, warnaPita.rgb, g.x * half(kuat.x));
    b = mix(b, warnaPita.rgb, g.y * half(kuat.y));
    return mix(b, warnaBibir.rgb, g.z * half(kuat.z));
}
"""

internal const val SHADER_LEMBAR = MEDAN + """
uniform float4 sorot;              // x, y, jari, pekat
uniform float surut;               // jari-jari sisa warna lama
layout(color) uniform half4 warnaSurut;
layout(color) uniform half4 warnaKilau;
layout(color) uniform half4 warnaOmbak;
layout(color) uniform half4 warnaBayang;

// Tumpukan goresan makin lebar makin tipis di gaya.css, dihitung sebagai satu lengkung.
half bayang(float d, float banyak, float a, float b) {
    float k = (sqrt(a * a + 4.0 * b * abs(d)) - a) / (2.0 * b);
    return half(1.0 - pow(1.0 - float(warnaBayang.a), clamp(banyak + 0.5 - k, 0.0, banyak)));
}

half4 main(float2 px) {
    float2 p = px / atur.y;
    float dy = p.y - muka.x;
    half4 dasar = half4(0.0);
    half kilau = 1.0;
    half badan = 1.0;
    if (dy < 64.0) {
        float g = goyang(p.x);
        float depan = dy - ombakDepan(p.x) + g;
        if (atur.z < 2.5) {
            float belakang = dy - (8.0 * sin(0.0228757 * p.x + 2.75 - muka.y) + 2.8 * sin(0.0350760 * p.x + 5.5 - 2.0 * muka.y) - 12.0) + g * 0.7 - muka.w;
            if (belakang < -14.5 && depan < -10.0) return half4(0.0);
            if (belakang > -14.5) {
                dasar = half4(warnaBayang.rgb, 1.0) * bayang(belakang, 12.0, 0.72, 0.0345);
                dasar = mix(dasar, warnaOmbak, half(clamp(belakang * atur.y + 0.5, 0.0, 1.0)));
            }
        }
        if (depan < 10.0) {
            half c = bayang(depan, 8.0, 0.76, 0.041);
            dasar = half4(warnaBayang.rgb, 1.0) * c + dasar * (1.0 - c);
        }
        kilau = half(clamp(depan * atur.y + 0.5, 0.0, 1.0));
        if (kilau <= 0.0) return dasar;
        badan = half(clamp((depan - 1.2) * atur.y + 0.5, 0.0, 1.0));
    }
    float2 v = p - pusat.xy;
    float j = length(v);
    float u = j / pusat.w;
    float t = max(0.0, min(min(1.0 - 0.8 * u, 1.03 - 0.92 * u), min(1.09 - 1.04 * u, 1.24 - 1.24 * u)));
    half3 b = mix(warnaPanel.rgb, warnaTeras.rgb, half(t * atur.w));
    if (surut > 0.0) b = mix(b, warnaSurut.rgb, half(clamp((surut - j) * atur.y + 0.5, 0.0, 1.0)));
    if (sorot.w > 0.0) {
        float s = length(p - sorot.xy) / sorot.z;
        float a = s < 0.78 ? max(0.0, s - 0.35) * 1.4419 : max(0.0, 1.0 - s) * 2.8182;
        b = mix(b, half3(1.0), half(a * sorot.w));
    }
    b = mix(warnaKilau.rgb, b, badan); // garisnya lewat di atas kilaunya juga, seperti di panggung.html
    if (j < pusat.z + 40.0) {
        float3 d = dorong(p);
        b = bergaris(b, garis(j - d.x, length(v / max(j, 0.001) - d.yz) / atur.y));
    }
    return mix(dasar, half4(b, 1.0), kilau);
}
"""

internal const val SHADER_KACA = MEDAN + """
uniform float4 kotak;              // lebar, tinggi, sudut, skala lapisannya
uniform float4 letak;              // tengah kaca di layar (satuan), tengah kaca di gambar (px)
uniform float4 lensa;              // tebal bibir, kuat belokan, perbesaran, -
uniform float2 kilap;              // pekat kilap, pengali (tombol mati lebih pudar)
layout(color) uniform half4 warnaTenang;

float keTepi(float2 p) {
    float2 a = abs(p) - (kotak.xy * 0.5 - kotak.z);
    return length(max(a, float2(0.0))) + min(max(a.x, a.y), 0.0) - kotak.z;
}

// Sama dengan lim() di air.js: 14 * tanh(v * besar / 14), sekaligus kemiringannya.
float2 besarkan(float v, float k) {
    float z = clamp(v * k / 14.0, -6.0, 6.0);
    float th = 1.0 - 2.0 / (exp(2.0 * z) + 1.0);
    return float2(14.0 * th, k * (1.0 - th * th));
}

half4 main(float2 px) {
    float2 p = (px - letak.zw) / atur.y;
    float r = kotak.z;
    float2 a = abs(p) - (kotak.xy * 0.5 - r);
    float2 arah = float2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
    float d;
    float2 n;
    float lengkung = 0.0;
    if (a.x > 0.0 && a.y > 0.0) {
        float l = max(length(a), 0.001);
        d = l - r;
        n = arah * a / l;
        lengkung = 1.0 / l;
    } else if (a.x > a.y) {
        d = a.x - r;
        n = float2(arah.x, 0.0);
    } else {
        d = a.y - r;
        n = float2(0.0, arah.y);
    }
    float tajam = atur.y * kotak.w;
    half luar = half(clamp(0.5 - d * tajam, 0.0, 1.0));
    if (luar <= 0.0) return half4(0.0);

    // Titik di belakang kaca yang kelihatan dari sini. Bibirnya membelokkan kuat, tengahnya cuma membesarkan sedikit.
    float2 q = p;
    float g = 0.0;
    float dg = 0.0;
    float2 miring = float2(0.0);
    if (atur.z < 0.5) {
        float t = clamp(1.0 + min(d, 0.0) / lensa.x, 0.0, 0.985);
        float w = sqrt(1.0 - t * t);
        g = lensa.y * (1.0 - w);
        if (t > 0.0 && t < 0.985) dg = lensa.y * t / (w * lensa.x);
        float2 bx = besarkan(p.x, lensa.z);
        float2 by = besarkan(p.y, lensa.z);
        q = p - n * g - float2(bx.x, by.x);
        miring = float2(bx.y, by.y);
    }
    float2 s = letak.xy + q * kotak.w;

    half air = 1.0;
    float dy = s.y - muka.x;
    if (dy < 64.0) air = half(clamp((dy - ombakDepan(s.x) + goyang(s.x)) * atur.y + 0.5, 0.0, 1.0));
    half3 b = warnaPanel.rgb;
    float2 v = s - pusat.xy;
    float j = length(v);
    if (air > 0.0 && j < pusat.z + 40.0) {
        float3 dr = dorong(s);
        float2 k = v / max(j, 0.001) - dr.yz;
        float nk = dot(n, k);
        k = k - n * (nk * dg) - (k - n * nk) * (g * lengkung) - k * miring;
        b = bergaris(b, garis(j - dr.x, length(k) / atur.y));
    }
    half4 o = half4(b * air, air);

    float dalam = -d;
    half tenang = warnaTenang.a * half(smoothstep(-2.0, 18.0, dalam));
    o = half4(warnaTenang.rgb, 1.0) * tenang + o * (1.0 - tenang);

    float putih = 1.0;
    float t = dot(p, float2(0.13917, 0.99027)) / (kotak.x * 0.13917 + kotak.y * 0.99027) + 0.5;
    putih *= 1.0 - kilap.y * (t < 0.38 ? kilap.x * (1.0 - t / 0.38) : max(0.0, t - 0.72) * 0.42857);
    if (dalam < 9.0) {
        putih *= 1.0 - kilap.y * 0.30 * (1.0 - smoothstep(-7.8, 7.8, dalam));
        putih *= 1.0 - kilap.y * 0.80 * smoothstep(-2.24, 2.24, keTepi(p - float2(0.0, 2.0)) - 1.0);
        putih *= 1.0 - kilap.y * 0.50 * smoothstep(-2.24, 2.24, keTepi(p + float2(0.0, 2.0)) - 1.0);
        float m = (p.x / kotak.x + p.y / kotak.y) * 0.5 + 0.5;
        float tepi = m < 0.3 ? mix(1.0, 0.45, m / 0.3) : m < 0.55 ? mix(0.45, 0.22, (m - 0.3) * 4.0) : m < 0.8 ? mix(0.22, 0.5, (m - 0.55) * 4.0) : mix(0.5, 0.95, (m - 0.8) * 5.0);
        putih *= 1.0 - tepi * clamp((1.2 - dalam) * tajam + 0.5, 0.0, 1.0);
    }
    half h = half(1.0 - putih);
    o = half4(h) + o * (1.0 - h);
    return o * luar;
}
"""

/**
 * box-shadow CSS untuk kotak bersudut bulat, dihitung langsung: mendatar dengan rumus pasti, tegak dengan empat sampel. BlurMaskFilter tidak
 * dipakai karena di GPU tiap bayangan yang bendanya sedang membesar atau bergeser setengah piksel dikaburkan ulang ke tekstur baru tiap bingkai,
 * dan di sini itu bisa dua puluh bayangan sekaligus. Seperti di CSS, tidak digambar di bawah bendanya sendiri. Semua dalam px.
 */
internal const val SHADER_BAYANG = """
uniform float4 kotak;              // setengah lebar, setengah tinggi, sudut, sigma
uniform float4 letak;              // tengah bayangannya, tengah bendanya
uniform float3 benda;              // setengah lebar, setengah tinggi, sudut
layout(color) uniform half4 warna;

// 0 di kiri, 1 di kanan: luas lengkung lonceng sampai x (dalam sigma * akar dua)
float2 luas(float2 x) {
    float2 a = abs(x);
    float2 n = 1.0 + (0.278393 + (0.230389 + 0.078108 * a * a) * a) * a;
    n *= n;
    return 0.5 + 0.5 * sign(x) * (1.0 - 1.0 / (n * n));
}

half4 main(float2 px) {
    float2 q = abs(px - letak.zw) - (benda.xy - benda.z);
    if (length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - benda.z < -1.0) return half4(0.0);
    float2 p = px - letak.xy;
    float s = kotak.w;
    float awal = clamp(p.y - 3.0 * s, -kotak.y, kotak.y);
    float akhir = clamp(p.y + 3.0 * s, -kotak.y, kotak.y);
    float langkah = (akhir - awal) * 0.25;
    if (langkah <= 0.0) return half4(0.0);
    float y = awal + 0.5 * langkah;
    float n = 0.0;
    for (int i = 0; i < 4; i++) {
        float masuk = max(0.0, abs(y) - (kotak.y - kotak.z));
        float x = kotak.x - kotak.z + sqrt(max(0.0, kotak.z * kotak.z - masuk * masuk));
        float2 u = luas((p.x + float2(-x, x)) * (0.7071068 / s));
        float t = (p.y - y) / s;
        n += (u.y - u.x) * exp(-0.5 * t * t);
        y += langkah;
    }
    float a = clamp(n * langkah * 0.3989423 / s, 0.0, 1.0) * float(warna.a);
    return half4(warna.rgb * half(a), half(a));
}
"""
