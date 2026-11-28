# Keep BluetoothDevice hidden getBatteryLevel() reflection target
-keepclassmembers class android.bluetooth.BluetoothDevice {
    public int getBatteryLevel();
}
