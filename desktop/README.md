# TimeSic Desktop (pre-release)

A YouTube Music desktop companion for Windows (`.exe`) and Linux (`.deb`). It is not a 1:1 port of the Android app, and it is separate from the stable TimeSic Android 1.0.0 release.

Official desktop build and smoke tests run in GitHub Actions on Linux and Windows runners before packaging.

The desktop package and installer identity have changed to TimeSic. Earlier Mochy/Xbibz preview installs may appear as a separate app, and their local settings may not carry over automatically; remove the old preview separately if you no longer need it.

```bash
cd desktop
npm install
npm start
```
