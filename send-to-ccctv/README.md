# Send to cccTV

Android app which adds "Send to cccTV" to the share menu, to open talks from media.ccc.de on a TV.
It needs the `-mrw` fork of cccTV, which has to be open on the TV. Both devices have to be in the same network.

The TV shows a code the first time, which has to be entered on the phone. After that, sharing a link opens it right away.
Opening the app from the launcher pairs without having a link yet.

The protocol is documented in `docs/link-api.md` of cccTV.

## Building

    ./gradlew :app:assembleDebug :app:testDebugUnitTest

Gradle downloads the required JDK if there is none.

* `SendActivity`: the whole user interface, one dialog
* `TvFinder`: finds TVs in the network (DNS-SD)
* `TvClient`: the protocol
* `PairedTvs`: tokens of paired TVs
