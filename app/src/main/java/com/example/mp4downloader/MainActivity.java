package com.example.mp4downloader;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.net.URL;

public class MainActivity extends Activity {
    EditText link;
    Button download;
    ProgressBar progress;
    TextView status;
    DownloadManager manager;
    long downloadId;
    Handler handler = new Handler();
    boolean downloading = false;

    Runnable updater = new Runnable() {
        public void run() {
            if (!downloading) return;
            DownloadManager.Query q = new DownloadManager.Query();
            q.setFilterById(downloadId);
            android.database.Cursor c = manager.query(q);
            if (c != null && c.moveToFirst()) {
                int total = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                int done = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                if (total > 0) {
                    int percent = (int)(done * 100L / total);
                    progress.setProgress(percent);
                    status.setText("डाउनलोड: " + percent + "%");
                }
                c.close();
            }
            handler.postDelayed(this, 500);
        }
    };

    BroadcastReceiver receiver = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) {
            downloading = false;
            handler.removeCallbacks(updater);
            DownloadManager.Query q = new DownloadManager.Query();
            q.setFilterById(downloadId);
            android.database.Cursor c = manager.query(q);
            if (c != null && c.moveToFirst()) {
                int result = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                if (result == DownloadManager.STATUS_SUCCESSFUL) {
                    progress.setProgress(100);
                    status.setText("डाउनलोड पूरा! Download फोल्डर देखें।");
                } else {
                    status.setText("डाउनलोड असफल हुआ। लिंक जाँचें।");
                }
                c.close();
            }
            download.setEnabled(true);
        }
    };

    public void onCreate(Bundle b) {
        super.onCreate(b);
        manager = (DownloadManager)getSystemService(DOWNLOAD_SERVICE);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(1);
        layout.setPadding(28, 40, 28, 20);

        TextView heading = new TextView(this);
        heading.setText("MP4 Downloader");
        heading.setTextSize(26);
        layout.addView(heading);

        link = new EditText(this);
        link.setHint("यहाँ MP4 लिंक पेस्ट करें");
        link.setSingleLine(true);
        layout.addView(link);

        download = new Button(this);
        download.setText("Download");
        layout.addView(download);

        progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);
        layout.addView(progress);

        status = new TextView(this);
        status.setText("डाउनलोड के लिए लिंक डालें");
        layout.addView(status);

        setContentView(layout);

        IntentFilter filter = new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(receiver, filter);
        }

        download.setOnClickListener(v -> startDownload());
    }

    void startDownload() {
        String address = link.getText().toString().trim();
        if (!address.startsWith("http://") && !address.startsWith("https://")) {
            status.setText("सही MP4 लिंक डालें।");
            return;
        }
        try {
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(address));
            request.setTitle("MP4 Video");
            request.setDescription("वीडियो डाउनलोड हो रहा है");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                    "Video_" + System.currentTimeMillis() + ".mp4");
            downloadId = manager.enqueue(request);
            downloading = true;
            progress.setProgress(0);
            status.setText("डाउनलोड शुरू...");
            download.setEnabled(false);
            handler.post(updater);
        } catch (Exception e) {
            status.setText("लिंक डाउनलोड नहीं हो सका।");
            download.setEnabled(true);
        }
    }

    protected void onDestroy() {
        handler.removeCallbacks(updater);
        try { unregisterReceiver(receiver); } catch (Exception e) {}
        super.onDestroy();
    }
}
