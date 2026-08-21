# HuntBox Burp Extension

Official Burp extension for integrating with **HuntBox** (huntbox.io).

## Installation
1. Download the latest `.jar` release from the [Releases](https://github.com/HuntBox/huntbox-burp/releases) page.
2. Open Burp Suite and navigate to the **Extensions** tab.
3. Click **Add**, select **Java** as the extension type, and choose your downloaded `.jar` file.
4. Verify that the extension loads successfully without errors.

## Building from Source
If you prefer to compile the extension yourself, ensure you have **Gradle** and a Java Development Kit (JDK) installed on your system. Run the following command in the project root:

```bash
gradle build
```

The compiled `.jar` file will be generated in `build/libs/`.