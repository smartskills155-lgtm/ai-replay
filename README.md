# AutoReply

An Android app that can automatically reply to WhatsApp notifications with a
fixed message or an AI-generated response.

## Download the APK

Every push to `main` builds a debug APK. To download it:

1. Open the repository's **Actions** tab and select **Build APK**.
2. Open the latest successful run.
3. Download the **AutoReply-APK** artifact and extract `app-debug.apk`.
4. Install the APK on an Android device. If updating an existing installation,
   Android may require uninstalling the old build first because debug builds
   are signed with a development key.

You can also start a build manually from **Actions → Build APK → Run workflow**.

## Configure the app

1. Grant the app notification access in Android settings.
2. Enable automatic replies and select which WhatsApp app to monitor.
3. Set a fixed reply message, or enable AI replies and provide an API key.

The app supports Anthropic Claude and OpenAI-compatible APIs. API keys are
stored in the app's local preferences on the device.
