# Why use AgeAssuranceKit?

An app may need to know whether a feature is appropriate for a teenager. A full birthday would reveal more than the app needs. Apple and Google can give the app a range such as **13–15**, and the app can respond without building a birthday form.

[Get the Swift package](https://github.com/michaelboeding/AgeAssuranceKit-Swift) · [Get the Android library](https://github.com/michaelboeding/AgeAssuranceKit-Android)

## What changes for someone using the app?

Imagine a timer app with optional shared groups. An individual countdown can keep working. If joining a group requires an age-related safeguard, the app can explain that decision at the point of use. This is an example. The kit has no built-in rule against group invites or any other feature.

- **When a range is available**, the app can act on it without displaying the person's age. The platform controls any system prompt.
- **When a range is missing**, the app can tell a decline from an error. It never has to pretend an unknown user is an adult.
- **When the check is disabled**, the library leaves the platform alone. The demos use this setting.

## Who should use it?

Use the kit if your app has a reason under applicable law to request a platform age signal. First confirm the app, distribution channel, user and timing are in scope. Platform eligibility alone cannot make that legal decision.

For example, California's Digital Age Assurance Act is scheduled to operate on **January 1, 2027**. Covered developers must request a signal when an app is downloaded and launched on a device. The transition for qualifying earlier installations of apps updated on or after January 1, 2026 runs **before July 1, 2027**. The law also limits unnecessary requests and sharing. Read [Civil Code §§ 1798.500–504 as amended by AB 1856](https://leginfo.legislature.ca.gov/faces/billNavClient.xhtml?bill_id=202520260AB1856), the [chaptered text](https://legiscan.com/CA/text/AB1856/id/3458545) and [§ 1798.505](https://codes.findlaw.com/ca/civil-code/civ-sect-1798-505/).

## What the kit handles

1. It takes the app's explicit decision to enable or skip a check.
2. It checks the platform's eligibility signal before asking for a range.
3. It translates platform responses into a small set of outcomes. It keeps custom ranges intact and rejects conflicting bounds.
4. It offers optional native notices. The host supplies the wording and chooses the next step.

## What stays with the app

Your team decides when to request a signal, which protections apply, what to do if a signal is missing, and how to handle existing accounts and any linked web experience. Consider conflicting age evidence, shared devices, account changes and any separate consent requirements. Receiving a range does not establish identity, prove parental consent, or certify compliance.

The library has no analytics, database, account requirement or independent network service. Apple and Google handle their own platform calls. Keep results out of logs, ad systems, tracking and unrelated apps. Reuse the code across products. Keep each product's result isolated.

## Read the platform guidance

- [Apple's regional requirements and supported OS versions](https://developer.apple.com/support/age-assurance/)
- [Apple's Declared Age Range integration guide](https://developer.apple.com/documentation/declaredagerange/requesting-people-share-their-age-range-with-your-app)
- [Google Play's regional protections](https://developer.android.com/distribute/age-appropriate-experiences/regional-protections)
- [Play Age Signals terms and data safety](https://developer.android.com/google/play/age-signals/overview)
- [Google's request and verification flow](https://developer.android.com/google/play/age-signals/request-age-signals)

Guidance reviewed December 25, 2026. Check the latest rules with qualified counsel before enabling production requests.
