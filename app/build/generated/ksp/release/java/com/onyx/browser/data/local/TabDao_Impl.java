package com.onyx.browser.data.local;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.onyx.browser.data.model.TabItem;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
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
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class TabDao_Impl implements TabDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<TabItem> __insertionAdapterOfTabItem;

  private final EntityDeletionOrUpdateAdapter<TabItem> __deletionAdapterOfTabItem;

  private final EntityDeletionOrUpdateAdapter<TabItem> __updateAdapterOfTabItem;

  private final SharedSQLiteStatement __preparedStmtOfDeleteTabById;

  private final SharedSQLiteStatement __preparedStmtOfClearNormalTabs;

  private final SharedSQLiteStatement __preparedStmtOfClearArchivedTabs;

  private final SharedSQLiteStatement __preparedStmtOfUpdateParentIdForChildren;

  private final SharedSQLiteStatement __preparedStmtOfUngroupTabsByGroupId;

  private final SharedSQLiteStatement __preparedStmtOfDeleteTabsByGroupId;

  private final SharedSQLiteStatement __preparedStmtOfSetTabArchived;

  public TabDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfTabItem = new EntityInsertionAdapter<TabItem>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `tabs` (`id`,`url`,`title`,`isIncognito`,`position`,`createdAt`,`lastAccessedAt`,`isHibernated`,`parentId`,`groupId`,`isArchived`,`archivedAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TabItem entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getUrl());
        statement.bindString(3, entity.getTitle());
        final int _tmp = entity.isIncognito() ? 1 : 0;
        statement.bindLong(4, _tmp);
        statement.bindLong(5, entity.getPosition());
        statement.bindLong(6, entity.getCreatedAt());
        statement.bindLong(7, entity.getLastAccessedAt());
        final int _tmp_1 = entity.isHibernated() ? 1 : 0;
        statement.bindLong(8, _tmp_1);
        if (entity.getParentId() == null) {
          statement.bindNull(9);
        } else {
          statement.bindString(9, entity.getParentId());
        }
        if (entity.getGroupId() == null) {
          statement.bindNull(10);
        } else {
          statement.bindString(10, entity.getGroupId());
        }
        final int _tmp_2 = entity.isArchived() ? 1 : 0;
        statement.bindLong(11, _tmp_2);
        statement.bindLong(12, entity.getArchivedAt());
      }
    };
    this.__deletionAdapterOfTabItem = new EntityDeletionOrUpdateAdapter<TabItem>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `tabs` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TabItem entity) {
        statement.bindString(1, entity.getId());
      }
    };
    this.__updateAdapterOfTabItem = new EntityDeletionOrUpdateAdapter<TabItem>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `tabs` SET `id` = ?,`url` = ?,`title` = ?,`isIncognito` = ?,`position` = ?,`createdAt` = ?,`lastAccessedAt` = ?,`isHibernated` = ?,`parentId` = ?,`groupId` = ?,`isArchived` = ?,`archivedAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final TabItem entity) {
        statement.bindString(1, entity.getId());
        statement.bindString(2, entity.getUrl());
        statement.bindString(3, entity.getTitle());
        final int _tmp = entity.isIncognito() ? 1 : 0;
        statement.bindLong(4, _tmp);
        statement.bindLong(5, entity.getPosition());
        statement.bindLong(6, entity.getCreatedAt());
        statement.bindLong(7, entity.getLastAccessedAt());
        final int _tmp_1 = entity.isHibernated() ? 1 : 0;
        statement.bindLong(8, _tmp_1);
        if (entity.getParentId() == null) {
          statement.bindNull(9);
        } else {
          statement.bindString(9, entity.getParentId());
        }
        if (entity.getGroupId() == null) {
          statement.bindNull(10);
        } else {
          statement.bindString(10, entity.getGroupId());
        }
        final int _tmp_2 = entity.isArchived() ? 1 : 0;
        statement.bindLong(11, _tmp_2);
        statement.bindLong(12, entity.getArchivedAt());
        statement.bindString(13, entity.getId());
      }
    };
    this.__preparedStmtOfDeleteTabById = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM tabs WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfClearNormalTabs = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM tabs WHERE isIncognito = 0";
        return _query;
      }
    };
    this.__preparedStmtOfClearArchivedTabs = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM tabs WHERE isIncognito = 0 AND isArchived = 1";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateParentIdForChildren = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE tabs SET parentId = ? WHERE parentId = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUngroupTabsByGroupId = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE tabs SET groupId = NULL WHERE groupId = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteTabsByGroupId = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM tabs WHERE groupId = ?";
        return _query;
      }
    };
    this.__preparedStmtOfSetTabArchived = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE tabs SET isArchived = ?, archivedAt = ?, isHibernated = ? WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insertTab(final TabItem tab, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfTabItem.insert(tab);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertTabs(final List<TabItem> tabs, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfTabItem.insert(tabs);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteTab(final TabItem tab, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfTabItem.handle(tab);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateTab(final TabItem tab, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfTabItem.handle(tab);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteTabById(final String tabId, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteTabById.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, tabId);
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
          __preparedStmtOfDeleteTabById.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object clearNormalTabs(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfClearNormalTabs.acquire();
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
          __preparedStmtOfClearNormalTabs.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object clearArchivedTabs(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfClearArchivedTabs.acquire();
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
          __preparedStmtOfClearArchivedTabs.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateParentIdForChildren(final String oldParentId, final String newParentId,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateParentIdForChildren.acquire();
        int _argIndex = 1;
        if (newParentId == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindString(_argIndex, newParentId);
        }
        _argIndex = 2;
        _stmt.bindString(_argIndex, oldParentId);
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
          __preparedStmtOfUpdateParentIdForChildren.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object ungroupTabsByGroupId(final String groupId,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUngroupTabsByGroupId.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, groupId);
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
          __preparedStmtOfUngroupTabsByGroupId.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteTabsByGroupId(final String groupId,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteTabsByGroupId.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, groupId);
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
          __preparedStmtOfDeleteTabsByGroupId.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object setTabArchived(final String tabId, final boolean isArchived, final long archivedAt,
      final boolean isHibernated, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfSetTabArchived.acquire();
        int _argIndex = 1;
        final int _tmp = isArchived ? 1 : 0;
        _stmt.bindLong(_argIndex, _tmp);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, archivedAt);
        _argIndex = 3;
        final int _tmp_1 = isHibernated ? 1 : 0;
        _stmt.bindLong(_argIndex, _tmp_1);
        _argIndex = 4;
        _stmt.bindString(_argIndex, tabId);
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
          __preparedStmtOfSetTabArchived.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<TabItem>> getAllNormalTabsFlow() {
    final String _sql = "SELECT * FROM tabs WHERE isIncognito = 0 ORDER BY position ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"tabs"}, new Callable<List<TabItem>>() {
      @Override
      @NonNull
      public List<TabItem> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "url");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfIsIncognito = CursorUtil.getColumnIndexOrThrow(_cursor, "isIncognito");
          final int _cursorIndexOfPosition = CursorUtil.getColumnIndexOrThrow(_cursor, "position");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfLastAccessedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastAccessedAt");
          final int _cursorIndexOfIsHibernated = CursorUtil.getColumnIndexOrThrow(_cursor, "isHibernated");
          final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
          final int _cursorIndexOfGroupId = CursorUtil.getColumnIndexOrThrow(_cursor, "groupId");
          final int _cursorIndexOfIsArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "isArchived");
          final int _cursorIndexOfArchivedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "archivedAt");
          final List<TabItem> _result = new ArrayList<TabItem>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TabItem _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpUrl;
            _tmpUrl = _cursor.getString(_cursorIndexOfUrl);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final boolean _tmpIsIncognito;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsIncognito);
            _tmpIsIncognito = _tmp != 0;
            final int _tmpPosition;
            _tmpPosition = _cursor.getInt(_cursorIndexOfPosition);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpLastAccessedAt;
            _tmpLastAccessedAt = _cursor.getLong(_cursorIndexOfLastAccessedAt);
            final boolean _tmpIsHibernated;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsHibernated);
            _tmpIsHibernated = _tmp_1 != 0;
            final String _tmpParentId;
            if (_cursor.isNull(_cursorIndexOfParentId)) {
              _tmpParentId = null;
            } else {
              _tmpParentId = _cursor.getString(_cursorIndexOfParentId);
            }
            final String _tmpGroupId;
            if (_cursor.isNull(_cursorIndexOfGroupId)) {
              _tmpGroupId = null;
            } else {
              _tmpGroupId = _cursor.getString(_cursorIndexOfGroupId);
            }
            final boolean _tmpIsArchived;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsArchived);
            _tmpIsArchived = _tmp_2 != 0;
            final long _tmpArchivedAt;
            _tmpArchivedAt = _cursor.getLong(_cursorIndexOfArchivedAt);
            _item = new TabItem(_tmpId,_tmpUrl,_tmpTitle,_tmpIsIncognito,_tmpPosition,_tmpCreatedAt,_tmpLastAccessedAt,_tmpIsHibernated,_tmpParentId,_tmpGroupId,_tmpIsArchived,_tmpArchivedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getAllNormalTabs(final Continuation<? super List<TabItem>> $completion) {
    final String _sql = "SELECT * FROM tabs WHERE isIncognito = 0 ORDER BY position ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<TabItem>>() {
      @Override
      @NonNull
      public List<TabItem> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "url");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfIsIncognito = CursorUtil.getColumnIndexOrThrow(_cursor, "isIncognito");
          final int _cursorIndexOfPosition = CursorUtil.getColumnIndexOrThrow(_cursor, "position");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfLastAccessedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastAccessedAt");
          final int _cursorIndexOfIsHibernated = CursorUtil.getColumnIndexOrThrow(_cursor, "isHibernated");
          final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
          final int _cursorIndexOfGroupId = CursorUtil.getColumnIndexOrThrow(_cursor, "groupId");
          final int _cursorIndexOfIsArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "isArchived");
          final int _cursorIndexOfArchivedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "archivedAt");
          final List<TabItem> _result = new ArrayList<TabItem>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TabItem _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpUrl;
            _tmpUrl = _cursor.getString(_cursorIndexOfUrl);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final boolean _tmpIsIncognito;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsIncognito);
            _tmpIsIncognito = _tmp != 0;
            final int _tmpPosition;
            _tmpPosition = _cursor.getInt(_cursorIndexOfPosition);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpLastAccessedAt;
            _tmpLastAccessedAt = _cursor.getLong(_cursorIndexOfLastAccessedAt);
            final boolean _tmpIsHibernated;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsHibernated);
            _tmpIsHibernated = _tmp_1 != 0;
            final String _tmpParentId;
            if (_cursor.isNull(_cursorIndexOfParentId)) {
              _tmpParentId = null;
            } else {
              _tmpParentId = _cursor.getString(_cursorIndexOfParentId);
            }
            final String _tmpGroupId;
            if (_cursor.isNull(_cursorIndexOfGroupId)) {
              _tmpGroupId = null;
            } else {
              _tmpGroupId = _cursor.getString(_cursorIndexOfGroupId);
            }
            final boolean _tmpIsArchived;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsArchived);
            _tmpIsArchived = _tmp_2 != 0;
            final long _tmpArchivedAt;
            _tmpArchivedAt = _cursor.getLong(_cursorIndexOfArchivedAt);
            _item = new TabItem(_tmpId,_tmpUrl,_tmpTitle,_tmpIsIncognito,_tmpPosition,_tmpCreatedAt,_tmpLastAccessedAt,_tmpIsHibernated,_tmpParentId,_tmpGroupId,_tmpIsArchived,_tmpArchivedAt);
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
  public Object getArchivedNormalTabs(final Continuation<? super List<TabItem>> $completion) {
    final String _sql = "SELECT * FROM tabs WHERE isIncognito = 0 AND isArchived = 1 ORDER BY archivedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<TabItem>>() {
      @Override
      @NonNull
      public List<TabItem> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "url");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfIsIncognito = CursorUtil.getColumnIndexOrThrow(_cursor, "isIncognito");
          final int _cursorIndexOfPosition = CursorUtil.getColumnIndexOrThrow(_cursor, "position");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfLastAccessedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastAccessedAt");
          final int _cursorIndexOfIsHibernated = CursorUtil.getColumnIndexOrThrow(_cursor, "isHibernated");
          final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
          final int _cursorIndexOfGroupId = CursorUtil.getColumnIndexOrThrow(_cursor, "groupId");
          final int _cursorIndexOfIsArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "isArchived");
          final int _cursorIndexOfArchivedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "archivedAt");
          final List<TabItem> _result = new ArrayList<TabItem>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final TabItem _item;
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpUrl;
            _tmpUrl = _cursor.getString(_cursorIndexOfUrl);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final boolean _tmpIsIncognito;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsIncognito);
            _tmpIsIncognito = _tmp != 0;
            final int _tmpPosition;
            _tmpPosition = _cursor.getInt(_cursorIndexOfPosition);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpLastAccessedAt;
            _tmpLastAccessedAt = _cursor.getLong(_cursorIndexOfLastAccessedAt);
            final boolean _tmpIsHibernated;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsHibernated);
            _tmpIsHibernated = _tmp_1 != 0;
            final String _tmpParentId;
            if (_cursor.isNull(_cursorIndexOfParentId)) {
              _tmpParentId = null;
            } else {
              _tmpParentId = _cursor.getString(_cursorIndexOfParentId);
            }
            final String _tmpGroupId;
            if (_cursor.isNull(_cursorIndexOfGroupId)) {
              _tmpGroupId = null;
            } else {
              _tmpGroupId = _cursor.getString(_cursorIndexOfGroupId);
            }
            final boolean _tmpIsArchived;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsArchived);
            _tmpIsArchived = _tmp_2 != 0;
            final long _tmpArchivedAt;
            _tmpArchivedAt = _cursor.getLong(_cursorIndexOfArchivedAt);
            _item = new TabItem(_tmpId,_tmpUrl,_tmpTitle,_tmpIsIncognito,_tmpPosition,_tmpCreatedAt,_tmpLastAccessedAt,_tmpIsHibernated,_tmpParentId,_tmpGroupId,_tmpIsArchived,_tmpArchivedAt);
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
  public Object getTabById(final String tabId, final Continuation<? super TabItem> $completion) {
    final String _sql = "SELECT * FROM tabs WHERE id = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, tabId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<TabItem>() {
      @Override
      @Nullable
      public TabItem call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfUrl = CursorUtil.getColumnIndexOrThrow(_cursor, "url");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfIsIncognito = CursorUtil.getColumnIndexOrThrow(_cursor, "isIncognito");
          final int _cursorIndexOfPosition = CursorUtil.getColumnIndexOrThrow(_cursor, "position");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfLastAccessedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastAccessedAt");
          final int _cursorIndexOfIsHibernated = CursorUtil.getColumnIndexOrThrow(_cursor, "isHibernated");
          final int _cursorIndexOfParentId = CursorUtil.getColumnIndexOrThrow(_cursor, "parentId");
          final int _cursorIndexOfGroupId = CursorUtil.getColumnIndexOrThrow(_cursor, "groupId");
          final int _cursorIndexOfIsArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "isArchived");
          final int _cursorIndexOfArchivedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "archivedAt");
          final TabItem _result;
          if (_cursor.moveToFirst()) {
            final String _tmpId;
            _tmpId = _cursor.getString(_cursorIndexOfId);
            final String _tmpUrl;
            _tmpUrl = _cursor.getString(_cursorIndexOfUrl);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final boolean _tmpIsIncognito;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfIsIncognito);
            _tmpIsIncognito = _tmp != 0;
            final int _tmpPosition;
            _tmpPosition = _cursor.getInt(_cursorIndexOfPosition);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpLastAccessedAt;
            _tmpLastAccessedAt = _cursor.getLong(_cursorIndexOfLastAccessedAt);
            final boolean _tmpIsHibernated;
            final int _tmp_1;
            _tmp_1 = _cursor.getInt(_cursorIndexOfIsHibernated);
            _tmpIsHibernated = _tmp_1 != 0;
            final String _tmpParentId;
            if (_cursor.isNull(_cursorIndexOfParentId)) {
              _tmpParentId = null;
            } else {
              _tmpParentId = _cursor.getString(_cursorIndexOfParentId);
            }
            final String _tmpGroupId;
            if (_cursor.isNull(_cursorIndexOfGroupId)) {
              _tmpGroupId = null;
            } else {
              _tmpGroupId = _cursor.getString(_cursorIndexOfGroupId);
            }
            final boolean _tmpIsArchived;
            final int _tmp_2;
            _tmp_2 = _cursor.getInt(_cursorIndexOfIsArchived);
            _tmpIsArchived = _tmp_2 != 0;
            final long _tmpArchivedAt;
            _tmpArchivedAt = _cursor.getLong(_cursorIndexOfArchivedAt);
            _result = new TabItem(_tmpId,_tmpUrl,_tmpTitle,_tmpIsIncognito,_tmpPosition,_tmpCreatedAt,_tmpLastAccessedAt,_tmpIsHibernated,_tmpParentId,_tmpGroupId,_tmpIsArchived,_tmpArchivedAt);
          } else {
            _result = null;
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
  public Object getNormalTabsCount(final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM tabs WHERE isIncognito = 0";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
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
