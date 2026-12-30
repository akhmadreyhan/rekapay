# Rekapay

An Android app that shows your GoPay, ShopeePay, DANA, BRImo, Livin', and BYOND balances on one screen and lets you pay with QRIS, Indonesia's QR payment standard, through any of them.

<p>
<img src="gambar/beranda.png" width="24%" alt="Home screen with six account balances">
<img src="gambar/bayar.png" width="24%" alt="Typing an amount and picking an account to pay from">
<img src="gambar/selesai.png" width="24%" alt="Marking a payment as done or cancelled">
<img src="gambar/samakan.png" width="24%" alt="Correcting a balance to match the real one">
</p>

The balances in these screenshots are made up. The app itself is in Indonesian.

This is a personal project, built so that checking six balances doesn't mean opening six apps. Rekapay can't read your real balances, so it keeps its own count: you enter a starting balance for each account, and it subtracts every payment you make. If the count drifts, type the real balance on the account's page and Rekapay records the difference.

## How to use it

1. Enter your starting balances. You can skip an account and fill it in later.
2. Tap Bayar QRIS (Pay QRIS), type the amount, and pick an account.
3. Pay as usual in the app that opens.
4. Go back to Rekapay and tap Selesai (Done), or Batalkan (Cancel) if you didn't pay.

The balance only changes after you tap Selesai. If someone can see your screen, tap the eye button to blur the amounts.

For anything that doesn't go through QRIS, tap Catat (Record) on the home screen. You can enter a purchase, a transfer, money moved between your own accounts, or incoming money, and the balance updates as soon as you save it.

## What it can't do yet

You still have to type those records yourself. The plan is to let you share a receipt to Rekapay and have it filled in for you, and to add a monthly spending summary after that.

## Your data

Rekapay has no internet permission, so your records stay on your phone. It never asks for a PIN, password, or OTP.

There is no backup. If you uninstall the app, your records are gone.

## Build it yourself

You need JDK 21 and Android SDK 37. The app runs on arm64 phones with Android 13 or newer.

```
git clone https://github.com/akhmadreyhan/rekapay.git
cd rekapay
./gradlew :app:assembleDebug
```

The APK ends up in `app/build/outputs/apk/debug`. To run all the tests:

```
./gradlew :inti:test :app:testDebugUnitTest
```

Rekapay is written in Kotlin with Jetpack Compose. The `inti` folder has the balance calculations and can be tested without Android. The `app` folder has the interface.
