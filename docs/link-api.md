# Opening talks from other devices

While cccTV is visible on the TV, paired devices in the same network can tell it to open a talk or to add one to the watchlist.
The app ["Send to cccTV"](../send-to-ccctv/README.md) for phones uses this. Nothing listens while cccTV is closed or in the background.

## Finding the TV

The TV announces the DNS-SD service `_ccctv._tcp`, named after the device. Use the announced port.
It is 22342, unless something else on the TV uses that port already.

All requests are POST requests with a JSON body, all responses are JSON. Errors look like `{"error": "..."}`.

## Pairing

Needed once per device.

    POST /v1/pair
    {"name": "My phone"}

The TV shows a code with six digits, which is valid for two minutes and up to five attempts. The response is `{}`,
or status 409 if another device is pairing right now.

    POST /v1/pair/confirm
    {"code": "123456"}

The response is `{"token": "..."}`, or status 403 if the code is wrong or not valid anymore. Keep the token.

## Opening a talk

    POST /v1/open
    Authorization: Bearer <token>
    Content-Type: application/json

    {"url": "https://media.ccc.de/v/40c3-2751-security-nightmares"}

| Status | Body | Meaning |
|---|---|---|
| 200 | `{"title": "Security Nightmares"}` | The page of the talk is open |
| 400 | `{"error": "..."}` | Not a link to a talk on media.ccc.de |
| 401 | `{"error": "..."}` | The device is not paired (anymore) |
| 403 | `{"error": "..."}` | Sent by a website (requests with an `Origin` header) |
| 404 | `{"error": "..."}` | There is no such talk (or path) |
| 405 | `{"error": "..."}` | Not a POST request |
| 500 | `{"error": "..."}` | The TV could not load the talk from media.ccc.de |

From a computer:

    TV=http://<address of the TV>:22342
    curl -d '{"name": "My computer"}' $TV/v1/pair
    curl -d '{"code": "<code on the TV>"}' $TV/v1/pair/confirm
    curl -H "Authorization: Bearer <token>" -d '{"url": "https://media.ccc.de/v/40c3-2751-security-nightmares"}' $TV/v1/open

## Adding a talk to the watchlist

    POST /v1/watch-later

Works like `/v1/open`, with the same body and responses, but does not show anything on the TV.
Status 200 means that the talk is on the watchlist.

## Security

* Paired devices can open talks from media.ccc.de and add them to the watchlist while cccTV is visible, nothing else. Other links are rejected.
* Everybody in the network can make the TV show a pairing code, but has to see the TV to use it.
* The TV only stores hashes of the tokens. Devices can be unpaired under "Paired Devices" in the menu.
* The connection is not encrypted. Somebody who can read the traffic in the local network could copy a token.
