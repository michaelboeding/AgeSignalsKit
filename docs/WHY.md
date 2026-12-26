# When should an app request an age range?

Use AgeAssuranceKit when a law requires your app to request an age signal from Apple or Google Play. A range such as **13–15** can be enough to choose the right protections without collecting a birthday.

Check which users, stores and app versions the law covers, and when it requires the request. Keep checks disabled elsewhere. The platform can report eligibility, but only your app knows which rules apply to its features.

## California example

[California’s Digital Age Assurance Act, as amended](https://leginfo.legislature.ca.gov/faces/billNavClient.xhtml?bill_id=202520260AB1856) is scheduled to apply on **January 1, 2027**. Covered developers request a signal when an app is downloaded and launched. Qualifying earlier installations of apps updated on or after January 1, 2026 have a transition period ending **before July 1, 2027**. See the [chaptered text](https://legiscan.com/CA/text/AB1856/id/3458545) and [Civil Code § 1798.505](https://codes.findlaw.com/ca/civil-code/civ-sect-1798-505/).

## What happens in the app?

The library checks platform eligibility, requests a range if applicable and sends the outcome to your code. Apple and Google control the system prompts. Your app decides how to handle a decline, an unavailable service or a range that crosses an age threshold.

A missing range tells you nothing about age. A shared range can be self-declared and cannot establish identity or parental consent. Keep results out of logs, analytics, advertising and other apps. Cancel pending requests when the active account changes.

## Platform guidance

- **Apple**  [Regions and OS versions](https://developer.apple.com/support/age-assurance/) · [Declared Age Range](https://developer.apple.com/documentation/declaredagerange/requesting-people-share-their-age-range-with-your-app)
- **Google Play**  [Regions](https://developer.android.com/distribute/age-appropriate-experiences/regional-protections) · [Terms and data safety](https://developer.android.com/google/play/age-signals/overview) · [Request flow](https://developer.android.com/google/play/age-signals/request-age-signals)

[AgeRangeKit for Apple platforms](https://github.com/michaelboeding/AgeRangeKit) · [AgeSignalsKit for Google Play](https://github.com/michaelboeding/AgeSignalsKit)
