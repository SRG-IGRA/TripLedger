::: {align="center"}
# TripLedger

### Plan trips. Track shared expenses. Settle up with confidence.

**A simple Android trip expense tracker for groups of friends and
travellers.**

[Download Android
APK](https://github.com/YOUR_GITHUB_USERNAME/TripLedger/releases/latest)
· [View Source Code](https://github.com/YOUR_GITHUB_USERNAME/TripLedger)
:::

------------------------------------------------------------------------

## About TripLedger

TripLedger helps friends and travel groups keep track of shared trip
costs in one place. Create a trip, add participants, record expenses,
see where the money is going, and work out who owes whom.

Whether you are planning a weekend getaway or a longer holiday,
TripLedger makes group expense tracking easier and more organised.

## Screenshots

## Screenshots

<p align="center">
  <img src="./screenshots/home-screen.webp"
       alt="TripLedger Home Screen" width="45%">

  <img src="./screenshots/create-trip.webp"
       alt="Create New Trip" width="45%">
</p>

<p align="center">
  <img src="./screenshots/trip-dashboard.webp"
       alt="Trip Dashboard" width="45%">

  <img src="./screenshots/expenses-and-spending.webp"
       alt="Expenses and Spending" width="45%">
</p>
## Features

-   **Create and manage trips** --- add a trip name, destination, dates,
    currency and description.
-   **Add trip members** --- keep the people travelling together in one
    trip.
-   **Record shared expenses** --- enter bills, amounts, payer, date and
    expense details.
-   **Split costs between friends** --- organise shared spending across
    trip participants.
-   **Track balances and settlements** --- see who has paid and review
    who owes whom.
-   **Understand your spending** --- view trip totals, expense counts,
    average daily spend and highest expenses.
-   **Explore spending breakdowns** --- review spending by category and
    by person.
-   **Review expense history** --- see recent bills and daily spending
    trends.
-   **Multiple currencies** --- choose from the currencies currently
    shown in the app: INR, USD, EUR and GBP.

## Download and install

1.  Open the [latest TripLedger
    release](https://github.com/YOUR_GITHUB_USERNAME/TripLedger/releases/latest).
2.  Download the `TripLedger.apk` file attached to the release.
3.  Open the downloaded APK on your Android device.
4.  If Android asks, allow installation from that source in your device
    settings.
5.  Follow the on-screen prompts to install the app.

Only install APK files that you trust and that come from the release you
intended to download.

## Build from source

You can open the Android project in Android Studio:

1.  Clone or download this repository.
2.  Open Android Studio.
3.  Choose **Open** and select the project folder (the folder containing
    `settings.gradle.kts`).
4.  Allow Android Studio to sync the Gradle project and download
    required dependencies.
5.  Select an emulator or connect an Android device.
6.  Build and run the app from Android Studio.

If the project requires additional local configuration, use the example
configuration files provided in the repository. Do not commit private
keys, passwords, signing credentials or other secrets.

## Project structure

``` text
TripLedger/
├── app/                    # Android application module
├── gradle/                 # Gradle wrapper configuration
├── build.gradle.kts        # Root Gradle build configuration
├── settings.gradle.kts     # Gradle project settings
├── gradle.properties       # Gradle properties
├── metadata.json           # Project metadata
├── screenshots/            # App screenshots used in this README
├── .gitignore
└── README.md
```

## Security and privacy

-   Do not publish API keys, passwords, signing keys, keystores or
    private configuration files.
-   Keep real secrets out of `.env` files and source control.
-   Review the app's data-storage and network behaviour before making
    privacy or offline-use claims.
-   Download and install releases only from a source you trust.

## Feedback

Found a problem or have an idea to improve TripLedger? Open an issue in
this GitHub repository and describe the problem or suggestion.

------------------------------------------------------------------------

::: {align="center"}
**TripLedger --- make shared trip expenses simpler.**
:::
