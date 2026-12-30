# Send to cccTV

Android app which adds two entries to the share menu for talks from media.ccc.de:

* "Send to cccTV" opens the talk on a TV
* "Watch later in cccTV" adds it to the watchlist there

It needs the version of cccTV in this repository, which has to be open on the TV. Both devices have to be in the same network.

The TV shows a code the first time, which has to be entered on the phone. After that, sharing a link opens it right away.
Opening the app from the launcher pairs without having a link yet.

The protocol is documented in [`docs/link-api.md`](../docs/link-api.md).

## Building

This is a Gradle project of its own, independent of the TV app. Run this in the folder `send-to-ccctv`:

    ./gradlew :app:assembleDebug :app:testDebugUnitTest

Gradle downloads the required JDK if there is none.

* `SendActivity`: the whole user interface, one dialog
* `TvFinder`: finds TVs in the network (DNS-SD)
* `TvClient`: the protocol
* `PairedTvs`: tokens of paired TVs
