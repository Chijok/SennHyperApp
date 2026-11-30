-keepclassmembers class android.bluetooth.BluetoothDevice {
    public int getBatteryLevel();
}
-keepclassmembers class android.bluetooth.BluetoothA2dp {
    public android.bluetooth.BluetoothCodecStatus getCodecStatus(android.bluetooth.BluetoothDevice);
}
