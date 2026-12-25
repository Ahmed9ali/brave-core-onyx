package com.onyx.browser.data.local;

import android.database.Cursor;
import androidx.annotation.NonNull;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.onyx.browser.data.model.UserScriptValueItem;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class UserScriptValueDao_Impl implements UserScriptValueDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<UserScriptValueItem> __insertionAdapterOfUserScriptValueItem;

  private final SharedSQLiteStatement __preparedStmtOfDeleteValue;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAllForScript;

  public UserScriptValueDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfUserScriptValueItem = new EntityInsertionAdapter<UserScriptValueItem>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `user_script_values` (`scriptId`,`key`,`value`) VALUES (?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final UserScriptValueItem entity) {
        statement.bindLong(1, entity.getScriptId());
        statement.bindString(2, entity.getKey());
        statement.bindString(3, entity.getValue());
      }
    };
    this.__preparedStmtOfDeleteValue = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM user_script_values WHERE scriptId = ? AND key = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteAllForScript = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM user_script_values WHERE scriptId = ?";
        return _query;
      }
    };
  }

  @Override
  public void setValue(final UserScriptValueItem value) {
    __db.assertNotSuspendingTransaction();
    __db.beginTransaction();
    try {
      __insertionAdapterOfUserScriptValueItem.insert(value);
      __db.setTransactionSuccessful();
    } finally {
      __db.endTransaction();
    }
  }

  @Override
  public void deleteValue(final long scriptId, final String key) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteValue.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, scriptId);
    _argIndex = 2;
    _stmt.bindString(_argIndex, key);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfDeleteValue.release(_stmt);
    }
  }

  @Override
  public void deleteAllForScript(final long scriptId) {
    __db.assertNotSuspendingTransaction();
    final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteAllForScript.acquire();
    int _argIndex = 1;
    _stmt.bindLong(_argIndex, scriptId);
    try {
      __db.beginTransaction();
      try {
        _stmt.executeUpdateDelete();
        __db.setTransactionSuccessful();
      } finally {
        __db.endTransaction();
      }
    } finally {
      __preparedStmtOfDeleteAllForScript.release(_stmt);
    }
  }

  @Override
  public String getValue(final long scriptId, final String key) {
    final String _sql = "SELECT value FROM user_script_values WHERE scriptId = ? AND key = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, scriptId);
    _argIndex = 2;
    _statement.bindString(_argIndex, key);
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final String _result;
      if (_cursor.moveToFirst()) {
        if (_cursor.isNull(0)) {
          _result = null;
        } else {
          _result = _cursor.getString(0);
        }
      } else {
        _result = null;
      }
      return _result;
    } finally {
      _cursor.close();
      _statement.release();
    }
  }

  @Override
  public List<String> listKeys(final long scriptId) {
    final String _sql = "SELECT key FROM user_script_values WHERE scriptId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, scriptId);
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final List<String> _result = new ArrayList<String>(_cursor.getCount());
      while (_cursor.moveToNext()) {
        final String _item;
        _item = _cursor.getString(0);
        _result.add(_item);
      }
      return _result;
    } finally {
      _cursor.close();
      _statement.release();
    }
  }

  @Override
  public List<UserScriptValueItem> getAllForScript(final long scriptId) {
    final String _sql = "SELECT * FROM user_script_values WHERE scriptId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, scriptId);
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final int _cursorIndexOfScriptId = CursorUtil.getColumnIndexOrThrow(_cursor, "scriptId");
      final int _cursorIndexOfKey = CursorUtil.getColumnIndexOrThrow(_cursor, "key");
      final int _cursorIndexOfValue = CursorUtil.getColumnIndexOrThrow(_cursor, "value");
      final List<UserScriptValueItem> _result = new ArrayList<UserScriptValueItem>(_cursor.getCount());
      while (_cursor.moveToNext()) {
        final UserScriptValueItem _item;
        final long _tmpScriptId;
        _tmpScriptId = _cursor.getLong(_cursorIndexOfScriptId);
        final String _tmpKey;
        _tmpKey = _cursor.getString(_cursorIndexOfKey);
        final String _tmpValue;
        _tmpValue = _cursor.getString(_cursorIndexOfValue);
        _item = new UserScriptValueItem(_tmpScriptId,_tmpKey,_tmpValue);
        _result.add(_item);
      }
      return _result;
    } finally {
      _cursor.close();
      _statement.release();
    }
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
