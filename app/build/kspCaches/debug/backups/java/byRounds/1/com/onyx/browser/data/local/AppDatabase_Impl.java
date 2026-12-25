package com.onyx.browser.data.local;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile TabDao _tabDao;

  private volatile TabGroupDao _tabGroupDao;

  private volatile HistoryDao _historyDao;

  private volatile BookmarkDao _bookmarkDao;

  private volatile DownloadDao _downloadDao;

  private volatile UserScriptDao _userScriptDao;

  private volatile UserScriptValueDao _userScriptValueDao;

  private volatile SitePermissionDao _sitePermissionDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(10) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `tabs` (`id` TEXT NOT NULL, `url` TEXT NOT NULL, `title` TEXT NOT NULL, `isIncognito` INTEGER NOT NULL, `position` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `lastAccessedAt` INTEGER NOT NULL, `isHibernated` INTEGER NOT NULL, `parentId` TEXT, `groupId` TEXT, `isArchived` INTEGER NOT NULL, `archivedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `tab_groups` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `colorHex` TEXT NOT NULL, `position` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `isCollapsed` INTEGER NOT NULL, PRIMARY KEY(`id`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `url` TEXT NOT NULL, `title` TEXT NOT NULL, `visitTime` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `bookmarks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `url` TEXT NOT NULL, `title` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `parentId` INTEGER NOT NULL, `position` INTEGER NOT NULL, `dateModified` INTEGER NOT NULL, `isFolder` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `downloads` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `downloadId` INTEGER NOT NULL, `url` TEXT NOT NULL, `fileName` TEXT NOT NULL, `filePath` TEXT NOT NULL, `mimeType` TEXT NOT NULL, `fileSize` INTEGER NOT NULL, `downloadedBytes` INTEGER NOT NULL, `status` INTEGER NOT NULL, `downloadTime` INTEGER NOT NULL, `etag` TEXT NOT NULL, `lastModified` TEXT NOT NULL, `sha256` TEXT NOT NULL, `md5` TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `user_scripts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `sourceUrl` TEXT, `order` INTEGER NOT NULL, `version` TEXT NOT NULL, `description` TEXT NOT NULL, `author` TEXT NOT NULL, `matchSummary` TEXT NOT NULL, `runAt` TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `user_script_values` (`scriptId` INTEGER NOT NULL, `key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`scriptId`, `key`))");
        db.execSQL("CREATE TABLE IF NOT EXISTS `site_permissions` (`domain` TEXT NOT NULL, `permissionType` TEXT NOT NULL, `state` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`domain`, `permissionType`))");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_site_permissions_permissionType` ON `site_permissions` (`permissionType`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_site_permissions_domain` ON `site_permissions` (`domain`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'fbf15f3ecc24ef5376e01de3a17d5242')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `tabs`");
        db.execSQL("DROP TABLE IF EXISTS `tab_groups`");
        db.execSQL("DROP TABLE IF EXISTS `history`");
        db.execSQL("DROP TABLE IF EXISTS `bookmarks`");
        db.execSQL("DROP TABLE IF EXISTS `downloads`");
        db.execSQL("DROP TABLE IF EXISTS `user_scripts`");
        db.execSQL("DROP TABLE IF EXISTS `user_script_values`");
        db.execSQL("DROP TABLE IF EXISTS `site_permissions`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsTabs = new HashMap<String, TableInfo.Column>(12);
        _columnsTabs.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("url", new TableInfo.Column("url", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("isIncognito", new TableInfo.Column("isIncognito", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("position", new TableInfo.Column("position", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("lastAccessedAt", new TableInfo.Column("lastAccessedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("isHibernated", new TableInfo.Column("isHibernated", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("parentId", new TableInfo.Column("parentId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("groupId", new TableInfo.Column("groupId", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("isArchived", new TableInfo.Column("isArchived", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabs.put("archivedAt", new TableInfo.Column("archivedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysTabs = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesTabs = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoTabs = new TableInfo("tabs", _columnsTabs, _foreignKeysTabs, _indicesTabs);
        final TableInfo _existingTabs = TableInfo.read(db, "tabs");
        if (!_infoTabs.equals(_existingTabs)) {
          return new RoomOpenHelper.ValidationResult(false, "tabs(com.onyx.browser.data.model.TabItem).\n"
                  + " Expected:\n" + _infoTabs + "\n"
                  + " Found:\n" + _existingTabs);
        }
        final HashMap<String, TableInfo.Column> _columnsTabGroups = new HashMap<String, TableInfo.Column>(6);
        _columnsTabGroups.put("id", new TableInfo.Column("id", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabGroups.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabGroups.put("colorHex", new TableInfo.Column("colorHex", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabGroups.put("position", new TableInfo.Column("position", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabGroups.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTabGroups.put("isCollapsed", new TableInfo.Column("isCollapsed", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysTabGroups = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesTabGroups = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoTabGroups = new TableInfo("tab_groups", _columnsTabGroups, _foreignKeysTabGroups, _indicesTabGroups);
        final TableInfo _existingTabGroups = TableInfo.read(db, "tab_groups");
        if (!_infoTabGroups.equals(_existingTabGroups)) {
          return new RoomOpenHelper.ValidationResult(false, "tab_groups(com.onyx.browser.data.model.TabGroupItem).\n"
                  + " Expected:\n" + _infoTabGroups + "\n"
                  + " Found:\n" + _existingTabGroups);
        }
        final HashMap<String, TableInfo.Column> _columnsHistory = new HashMap<String, TableInfo.Column>(4);
        _columnsHistory.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHistory.put("url", new TableInfo.Column("url", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHistory.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHistory.put("visitTime", new TableInfo.Column("visitTime", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysHistory = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesHistory = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoHistory = new TableInfo("history", _columnsHistory, _foreignKeysHistory, _indicesHistory);
        final TableInfo _existingHistory = TableInfo.read(db, "history");
        if (!_infoHistory.equals(_existingHistory)) {
          return new RoomOpenHelper.ValidationResult(false, "history(com.onyx.browser.data.model.HistoryItem).\n"
                  + " Expected:\n" + _infoHistory + "\n"
                  + " Found:\n" + _existingHistory);
        }
        final HashMap<String, TableInfo.Column> _columnsBookmarks = new HashMap<String, TableInfo.Column>(8);
        _columnsBookmarks.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookmarks.put("url", new TableInfo.Column("url", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookmarks.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookmarks.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookmarks.put("parentId", new TableInfo.Column("parentId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookmarks.put("position", new TableInfo.Column("position", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookmarks.put("dateModified", new TableInfo.Column("dateModified", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookmarks.put("isFolder", new TableInfo.Column("isFolder", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysBookmarks = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesBookmarks = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoBookmarks = new TableInfo("bookmarks", _columnsBookmarks, _foreignKeysBookmarks, _indicesBookmarks);
        final TableInfo _existingBookmarks = TableInfo.read(db, "bookmarks");
        if (!_infoBookmarks.equals(_existingBookmarks)) {
          return new RoomOpenHelper.ValidationResult(false, "bookmarks(com.onyx.browser.data.model.BookmarkItem).\n"
                  + " Expected:\n" + _infoBookmarks + "\n"
                  + " Found:\n" + _existingBookmarks);
        }
        final HashMap<String, TableInfo.Column> _columnsDownloads = new HashMap<String, TableInfo.Column>(14);
        _columnsDownloads.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("downloadId", new TableInfo.Column("downloadId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("url", new TableInfo.Column("url", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("fileName", new TableInfo.Column("fileName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("filePath", new TableInfo.Column("filePath", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("mimeType", new TableInfo.Column("mimeType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("fileSize", new TableInfo.Column("fileSize", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("downloadedBytes", new TableInfo.Column("downloadedBytes", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("status", new TableInfo.Column("status", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("downloadTime", new TableInfo.Column("downloadTime", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("etag", new TableInfo.Column("etag", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("lastModified", new TableInfo.Column("lastModified", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("sha256", new TableInfo.Column("sha256", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsDownloads.put("md5", new TableInfo.Column("md5", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysDownloads = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesDownloads = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoDownloads = new TableInfo("downloads", _columnsDownloads, _foreignKeysDownloads, _indicesDownloads);
        final TableInfo _existingDownloads = TableInfo.read(db, "downloads");
        if (!_infoDownloads.equals(_existingDownloads)) {
          return new RoomOpenHelper.ValidationResult(false, "downloads(com.onyx.browser.data.model.DownloadItem).\n"
                  + " Expected:\n" + _infoDownloads + "\n"
                  + " Found:\n" + _existingDownloads);
        }
        final HashMap<String, TableInfo.Column> _columnsUserScripts = new HashMap<String, TableInfo.Column>(10);
        _columnsUserScripts.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScripts.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScripts.put("enabled", new TableInfo.Column("enabled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScripts.put("sourceUrl", new TableInfo.Column("sourceUrl", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScripts.put("order", new TableInfo.Column("order", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScripts.put("version", new TableInfo.Column("version", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScripts.put("description", new TableInfo.Column("description", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScripts.put("author", new TableInfo.Column("author", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScripts.put("matchSummary", new TableInfo.Column("matchSummary", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScripts.put("runAt", new TableInfo.Column("runAt", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysUserScripts = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesUserScripts = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoUserScripts = new TableInfo("user_scripts", _columnsUserScripts, _foreignKeysUserScripts, _indicesUserScripts);
        final TableInfo _existingUserScripts = TableInfo.read(db, "user_scripts");
        if (!_infoUserScripts.equals(_existingUserScripts)) {
          return new RoomOpenHelper.ValidationResult(false, "user_scripts(com.onyx.browser.data.model.UserScriptItem).\n"
                  + " Expected:\n" + _infoUserScripts + "\n"
                  + " Found:\n" + _existingUserScripts);
        }
        final HashMap<String, TableInfo.Column> _columnsUserScriptValues = new HashMap<String, TableInfo.Column>(3);
        _columnsUserScriptValues.put("scriptId", new TableInfo.Column("scriptId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScriptValues.put("key", new TableInfo.Column("key", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsUserScriptValues.put("value", new TableInfo.Column("value", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysUserScriptValues = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesUserScriptValues = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoUserScriptValues = new TableInfo("user_script_values", _columnsUserScriptValues, _foreignKeysUserScriptValues, _indicesUserScriptValues);
        final TableInfo _existingUserScriptValues = TableInfo.read(db, "user_script_values");
        if (!_infoUserScriptValues.equals(_existingUserScriptValues)) {
          return new RoomOpenHelper.ValidationResult(false, "user_script_values(com.onyx.browser.data.model.UserScriptValueItem).\n"
                  + " Expected:\n" + _infoUserScriptValues + "\n"
                  + " Found:\n" + _existingUserScriptValues);
        }
        final HashMap<String, TableInfo.Column> _columnsSitePermissions = new HashMap<String, TableInfo.Column>(4);
        _columnsSitePermissions.put("domain", new TableInfo.Column("domain", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSitePermissions.put("permissionType", new TableInfo.Column("permissionType", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSitePermissions.put("state", new TableInfo.Column("state", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSitePermissions.put("updatedAt", new TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysSitePermissions = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesSitePermissions = new HashSet<TableInfo.Index>(2);
        _indicesSitePermissions.add(new TableInfo.Index("index_site_permissions_permissionType", false, Arrays.asList("permissionType"), Arrays.asList("ASC")));
        _indicesSitePermissions.add(new TableInfo.Index("index_site_permissions_domain", false, Arrays.asList("domain"), Arrays.asList("ASC")));
        final TableInfo _infoSitePermissions = new TableInfo("site_permissions", _columnsSitePermissions, _foreignKeysSitePermissions, _indicesSitePermissions);
        final TableInfo _existingSitePermissions = TableInfo.read(db, "site_permissions");
        if (!_infoSitePermissions.equals(_existingSitePermissions)) {
          return new RoomOpenHelper.ValidationResult(false, "site_permissions(com.onyx.browser.data.model.SitePermissionEntity).\n"
                  + " Expected:\n" + _infoSitePermissions + "\n"
                  + " Found:\n" + _existingSitePermissions);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "fbf15f3ecc24ef5376e01de3a17d5242", "bcd3736c067b0ff76d67a57089a82ae8");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "tabs","tab_groups","history","bookmarks","downloads","user_scripts","user_script_values","site_permissions");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    try {
      super.beginTransaction();
      _db.execSQL("DELETE FROM `tabs`");
      _db.execSQL("DELETE FROM `tab_groups`");
      _db.execSQL("DELETE FROM `history`");
      _db.execSQL("DELETE FROM `bookmarks`");
      _db.execSQL("DELETE FROM `downloads`");
      _db.execSQL("DELETE FROM `user_scripts`");
      _db.execSQL("DELETE FROM `user_script_values`");
      _db.execSQL("DELETE FROM `site_permissions`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(TabDao.class, TabDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(TabGroupDao.class, TabGroupDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(HistoryDao.class, HistoryDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(BookmarkDao.class, BookmarkDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(DownloadDao.class, DownloadDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(UserScriptDao.class, UserScriptDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(UserScriptValueDao.class, UserScriptValueDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(SitePermissionDao.class, SitePermissionDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public TabDao tabDao() {
    if (_tabDao != null) {
      return _tabDao;
    } else {
      synchronized(this) {
        if(_tabDao == null) {
          _tabDao = new TabDao_Impl(this);
        }
        return _tabDao;
      }
    }
  }

  @Override
  public TabGroupDao tabGroupDao() {
    if (_tabGroupDao != null) {
      return _tabGroupDao;
    } else {
      synchronized(this) {
        if(_tabGroupDao == null) {
          _tabGroupDao = new TabGroupDao_Impl(this);
        }
        return _tabGroupDao;
      }
    }
  }

  @Override
  public HistoryDao historyDao() {
    if (_historyDao != null) {
      return _historyDao;
    } else {
      synchronized(this) {
        if(_historyDao == null) {
          _historyDao = new HistoryDao_Impl(this);
        }
        return _historyDao;
      }
    }
  }

  @Override
  public BookmarkDao bookmarkDao() {
    if (_bookmarkDao != null) {
      return _bookmarkDao;
    } else {
      synchronized(this) {
        if(_bookmarkDao == null) {
          _bookmarkDao = new BookmarkDao_Impl(this);
        }
        return _bookmarkDao;
      }
    }
  }

  @Override
  public DownloadDao downloadDao() {
    if (_downloadDao != null) {
      return _downloadDao;
    } else {
      synchronized(this) {
        if(_downloadDao == null) {
          _downloadDao = new DownloadDao_Impl(this);
        }
        return _downloadDao;
      }
    }
  }

  @Override
  public UserScriptDao userScriptDao() {
    if (_userScriptDao != null) {
      return _userScriptDao;
    } else {
      synchronized(this) {
        if(_userScriptDao == null) {
          _userScriptDao = new UserScriptDao_Impl(this);
        }
        return _userScriptDao;
      }
    }
  }

  @Override
  public UserScriptValueDao userScriptValueDao() {
    if (_userScriptValueDao != null) {
      return _userScriptValueDao;
    } else {
      synchronized(this) {
        if(_userScriptValueDao == null) {
          _userScriptValueDao = new UserScriptValueDao_Impl(this);
        }
        return _userScriptValueDao;
      }
    }
  }

  @Override
  public SitePermissionDao sitePermissionDao() {
    if (_sitePermissionDao != null) {
      return _sitePermissionDao;
    } else {
      synchronized(this) {
        if(_sitePermissionDao == null) {
          _sitePermissionDao = new SitePermissionDao_Impl(this);
        }
        return _sitePermissionDao;
      }
    }
  }
}
