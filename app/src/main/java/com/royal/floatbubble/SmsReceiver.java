package com.royal.floatbubble;

import android.content.*;
import android.content.ContentValues;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.net.Uri;

public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!"android.provider.Telephony.SMS_DELIVER".equals(intent.getAction()))
            return;

        Bundle bundle = intent.getExtras();
        if (bundle == null) return;

        Object[] pdus = (Object[]) bundle.get("pdus");
        if (pdus == null) return;

        String format = bundle.getString("format");

        for (Object pdu : pdus) {
            try {
                SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu, format);
                if (sms == null) continue;

                ContentValues values = new ContentValues();
                values.put("address", sms.getOriginatingAddress());
                values.put("body", sms.getMessageBody());
                values.put("date", System.currentTimeMillis());
                values.put("read", 0);
                values.put("type", 1);

                context.getContentResolver().insert(
                    Uri.parse("content://sms/inbox"), values
                );
            } catch (Exception ignored) {}
        }
    }
}
