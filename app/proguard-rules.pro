-keepclassmembers class android.bluetooth.BluetoothDevice {
    public int getBatteryLevel();
}
-keepclassmembers class android.bluetooth.BluetoothA2dp {
    public android.bluetooth.BluetoothCodecStatus getCodecStatus(android.bluetooth.BluetoothDevice);
    public android.bluetooth.BluetoothCodecStatus getCodecStatus();
}
-keepclassmembers class android.bluetooth.BluetoothCodecConfig {
    public ** getExtendedCodecType();
}
-keep class android.bluetooth.BluetoothCodecType { *; }
