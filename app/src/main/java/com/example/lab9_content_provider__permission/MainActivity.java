package com.example.lab9_content_provider__permission;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_CODE_READ_CONTACTS = 100;
    private ListView lvContacts;
    private ArrayList<Contact> listContacts;
    private ContactAdapter adapter;

    class Contact {
        String name;
        String phone;
        public Contact(String name, String phone) {
            this.name = name;
            this.phone = phone;
        }
    }

    class ContactAdapter extends ArrayAdapter<Contact> {
        public ContactAdapter(Context context, ArrayList<Contact> contacts) {
            super(context, 0, contacts);
        }

        @NonNull
        @Override
        public View getView(int position, View convertView, @NonNull ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(getContext()).inflate(R.layout.item_contact, parent, false);
            }
            Contact contact = getItem(position);
            TextView tvName = convertView.findViewById(R.id.tvContactName);
            TextView tvPhone = convertView.findViewById(R.id.tvContactPhone);

            if (contact != null) {
                tvName.setText(contact.name);
                tvPhone.setText(contact.phone);
            }
            return convertView;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        lvContacts = findViewById(R.id.lvContacts);
        listContacts = new ArrayList<>();
        adapter = new ContactAdapter(this, listContacts);
        lvContacts.setAdapter(adapter);

        // Gọi hộp thoại hỏi ngay khi mở app
        showConnectDialog();
    }

    // Hàm tạo hộp thoại hỏi người dùng mỗi lần vào app
    private void showConnectDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Kết nối danh bạ")
                .setMessage("Bạn có muốn ứng dụng lấy dữ liệu từ danh bạ điện thoại không?")
                .setCancelable(false)
                .setPositiveButton("Đồng ý", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // Người dùng đồng ý -> Bắt đầu kiểm tra quyền hệ thống
                        checkAndRequestPermission();
                    }
                })
                .setNegativeButton("Không", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        // Người dùng từ chối -> Xóa trắng danh sách
                        listContacts.clear();
                        adapter.notifyDataSetChanged();
                        Toast.makeText(MainActivity.this, "Đã từ chối kết nối danh bạ", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void checkAndRequestPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_CONTACTS}, REQUEST_CODE_READ_CONTACTS);
        } else {
            readPhoneContacts();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_READ_CONTACTS) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                readPhoneContacts();
            } else {
                Toast.makeText(this, "Bạn chưa cấp quyền truy cập hệ thống!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @SuppressLint("Range")
    private void readPhoneContacts() {
        // Clear danh sách cũ trước khi load mới để không bị trùng lặp khi xoay màn hình
        listContacts.clear();
        ContentResolver resolver = getContentResolver();
        Cursor cursor = resolver.query(ContactsContract.Contacts.CONTENT_URI, null, null, null, null);

        if (cursor != null && cursor.getCount() > 0) {
            while (cursor.moveToNext()) {
                String id = cursor.getString(cursor.getColumnIndex(ContactsContract.Contacts._ID));
                String name = cursor.getString(cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME));
                int hasPhoneNumber = Integer.parseInt(cursor.getString(cursor.getColumnIndex(ContactsContract.Contacts.HAS_PHONE_NUMBER)));

                if (hasPhoneNumber > 0) {
                    Cursor phoneCursor = resolver.query(
                            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            null,
                            ContactsContract.CommonDataKinds.Phone.CONTACT_ID + " = ?",
                            new String[]{id}, null);

                    if (phoneCursor != null) {
                        while (phoneCursor.moveToNext()) {
                            String phoneNumber = phoneCursor.getString(phoneCursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER));
                            listContacts.add(new Contact(name, phoneNumber));
                        }
                        phoneCursor.close();
                    }
                }
            }
            cursor.close();
            adapter.notifyDataSetChanged();
            Toast.makeText(this, "Đã tải danh bạ thành công!", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Danh bạ trống!", Toast.LENGTH_SHORT).show();
        }
    }
}