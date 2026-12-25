package com.onyx.browser.data.local;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.onyx.browser.data.model.SitePermissionEntity;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class SitePermissionDao_Impl implements SitePermissionDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<SitePermissionEntity> __insertionAdapterOfSitePermissionEntity;

  private final SharedSQLiteStatement __preparedStmtOfDeletePermission;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAllForDomain;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAll;

  public SitePermissionDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfSitePermissionEntity = new EntityInsertionAdapter<SitePermissionEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `site_permissions` (`domain`,`permissionType`,`state`,`updatedAt`) VALUES (?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SitePermissionEntity entity) {
        statement.bindString(1, entity.getDomain());
        statement.bindString(2, entity.getPermissionType());
        statement.bindString(3, entity.getState());
        statement.bindLong(4, entity.getUpdatedAt());
      }
    };
    this.__preparedStmtOfDeletePermission = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM site_permissions WHERE domain = ? AND permissionType = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteAllForDomain = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM site_permissions WHERE domain = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM site_permissions";
        return _query;
      }
    };
  }

  @Override
  public Object upsertPermission(final SitePermissionEntity entity,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfSitePermissionEntity.insert(entity);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object upsertPermissions(final List<SitePermissionEntity> entities,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfSitePermissionEntity.insert(entities);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deletePermission(final String domain, final String permissionType,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeletePermission.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, domain);
        _argIndex = 2;
        _stmt.bindString(_argIndex, permissionType);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeletePermission.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteAllForDomain(final String domain,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteAllForDomain.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, domain);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteAllForDomain.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteAll(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteAll.acquire();
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfDeleteAll.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object getAllPermissions(
      final Continuation<? super List<SitePermissionEntity>> $completion) {
    final String _sql = "SELECT * FROM site_permissions";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<SitePermissionEntity>>() {
      @Override
      @NonNull
      public List<SitePermissionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDomain = CursorUtil.getColumnIndexOrThrow(_cursor, "domain");
          final int _cursorIndexOfPermissionType = CursorUtil.getColumnIndexOrThrow(_cursor, "permissionType");
          final int _cursorIndexOfState = CursorUtil.getColumnIndexOrThrow(_cursor, "state");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<SitePermissionEntity> _result = new ArrayList<SitePermissionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SitePermissionEntity _item;
            final String _tmpDomain;
            _tmpDomain = _cursor.getString(_cursorIndexOfDomain);
            final String _tmpPermissionType;
            _tmpPermissionType = _cursor.getString(_cursorIndexOfPermissionType);
            final String _tmpState;
            _tmpState = _cursor.getString(_cursorIndexOfState);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new SitePermissionEntity(_tmpDomain,_tmpPermissionType,_tmpState,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public List<SitePermissionEntity> getAllPermissionsBlocking() {
    final String _sql = "SELECT * FROM site_permissions";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    __db.assertNotSuspendingTransaction();
    final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
    try {
      final int _cursorIndexOfDomain = CursorUtil.getColumnIndexOrThrow(_cursor, "domain");
      final int _cursorIndexOfPermissionType = CursorUtil.getColumnIndexOrThrow(_cursor, "permissionType");
      final int _cursorIndexOfState = CursorUtil.getColumnIndexOrThrow(_cursor, "state");
      final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
      final List<SitePermissionEntity> _result = new ArrayList<SitePermissionEntity>(_cursor.getCount());
      while (_cursor.moveToNext()) {
        final SitePermissionEntity _item;
        final String _tmpDomain;
        _tmpDomain = _cursor.getString(_cursorIndexOfDomain);
        final String _tmpPermissionType;
        _tmpPermissionType = _cursor.getString(_cursorIndexOfPermissionType);
        final String _tmpState;
        _tmpState = _cursor.getString(_cursorIndexOfState);
        final long _tmpUpdatedAt;
        _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
        _item = new SitePermissionEntity(_tmpDomain,_tmpPermissionType,_tmpState,_tmpUpdatedAt);
        _result.add(_item);
      }
      return _result;
    } finally {
      _cursor.close();
      _statement.release();
    }
  }

  @Override
  public Object getPermissionsForDomain(final String domain,
      final Continuation<? super List<SitePermissionEntity>> $completion) {
    final String _sql = "SELECT * FROM site_permissions WHERE domain = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, domain);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<SitePermissionEntity>>() {
      @Override
      @NonNull
      public List<SitePermissionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDomain = CursorUtil.getColumnIndexOrThrow(_cursor, "domain");
          final int _cursorIndexOfPermissionType = CursorUtil.getColumnIndexOrThrow(_cursor, "permissionType");
          final int _cursorIndexOfState = CursorUtil.getColumnIndexOrThrow(_cursor, "state");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<SitePermissionEntity> _result = new ArrayList<SitePermissionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SitePermissionEntity _item;
            final String _tmpDomain;
            _tmpDomain = _cursor.getString(_cursorIndexOfDomain);
            final String _tmpPermissionType;
            _tmpPermissionType = _cursor.getString(_cursorIndexOfPermissionType);
            final String _tmpState;
            _tmpState = _cursor.getString(_cursorIndexOfState);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new SitePermissionEntity(_tmpDomain,_tmpPermissionType,_tmpState,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getDomainsByTypeAndState(final String permissionType, final String state,
      final Continuation<? super List<SitePermissionEntity>> $completion) {
    final String _sql = "SELECT * FROM site_permissions WHERE permissionType = ? AND state = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, permissionType);
    _argIndex = 2;
    _statement.bindString(_argIndex, state);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<SitePermissionEntity>>() {
      @Override
      @NonNull
      public List<SitePermissionEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfDomain = CursorUtil.getColumnIndexOrThrow(_cursor, "domain");
          final int _cursorIndexOfPermissionType = CursorUtil.getColumnIndexOrThrow(_cursor, "permissionType");
          final int _cursorIndexOfState = CursorUtil.getColumnIndexOrThrow(_cursor, "state");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<SitePermissionEntity> _result = new ArrayList<SitePermissionEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SitePermissionEntity _item;
            final String _tmpDomain;
            _tmpDomain = _cursor.getString(_cursorIndexOfDomain);
            final String _tmpPermissionType;
            _tmpPermissionType = _cursor.getString(_cursorIndexOfPermissionType);
            final String _tmpState;
            _tmpState = _cursor.getString(_cursorIndexOfState);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new SitePermissionEntity(_tmpDomain,_tmpPermissionType,_tmpState,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getAllConfiguredDomains(final Continuation<? super List<String>> $completion) {
    final String _sql = "SELECT DISTINCT domain FROM site_permissions ORDER BY domain ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<String>>() {
      @Override
      @NonNull
      public List<String> call() throws Exception {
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
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
