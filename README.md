<div align="center">
<img width="1200" height="475" alt="GHBanner" src="https://ai.google.dev/static/site-assets/images/share-ais-513315318.png" />
</div>

# Run and deploy your AI Studio app

This contains everything you need to run your app locally.

View your app in AI Studio: https://ai.studio/apps/9470f6e0-64bd-45c2-b811-06cbddffb537

## Run Locally

**Prerequisites:**  [Android Studio](https://developer.android.com/studio)


1. Open Android Studio
2. Select **Open** and choose the directory containing this project
3. Allow Android Studio to fix any incompatibilities as it imports the project.
4. Create a file named `.env` in the project directory and set `GEMINI_API_KEY` in that file to your Gemini API key (see `.env.example` for an example)
5. Run the app on an emulator or physical device.

## Build a signed release APK

The **Build release APK** workflow signs a release build using the upload keystore. Add these repository Actions secrets before running it:

- `KEYSTORE_BASE64`: base64-encoded keystore file
- `GOOGLE_SERVICES_JSON_BASE64`: base64-encoded `google-services.json`
- `STORE_PASSWORD`: keystore password
- `KEY_PASSWORD`: key password for the `upload` alias

In GitHub, open **Actions → Build release APK → Run workflow**. Download the `release-apk` artifact when the run completes. Never commit the keystore, Firebase config, or their secrets.

If you have already published your app in AI Studio, please [request an upload key reset](https://support.google.com/googleplay/android-developer/answer/9842756#zippy=%2Crequest-an-upload-key-reset) in Google Play Console.
