/**
 * Native library provider for NATIVES_NAME_FRIENDLY.
 */
module net.fokinatorr.sparkle.core.natives.NATIVES_NAME_LOWER_NODASH {
    requires net.fokinatorr.sparkle.core;

    provides net.fokinatorr.sparkle.NativeExtractor with net.fokinatorr.sparkle.natives.NativeExtractorImpl;
}