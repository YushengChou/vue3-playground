<template>
  <Transition name="calendar-page" mode="out-in">
  <main v-if="!authReady || (!guestMode && user && (!pairingReady || (calendarId && !calendarReady)))" class="calendar-loading" :class="{ 'calendar-loading--dark': theme === 'dark' }" aria-live="polite" aria-label="UsDay 載入中">
    <div class="loading-heart" aria-hidden="true">
      <span class="loading-ring" />
      <img src="/icons/icon-180.png" alt="" />
    </div>
    <h1>UsDay</h1>
    <p>載入中…</p>
  </main>
  <main v-else-if="!user && !guestMode" class="auth-page" :class="{ 'auth-page--dark': theme === 'dark' }">
    <section class="auth-card">
      <img class="auth-heart" src="/icons/icon-180.png" alt="" aria-hidden="true" />
      <p class="eyebrow">SHARED CALENDAR</p>
      <h1>把你們的重要日子<br>留在 UsDay</h1>
      <p>和另一半同步行程、紀念日與生日；重要的約定不再錯過。</p>
      <div class="auth-perks"><span>✦ 即時共享</span><span>✦ 年度紀念日提醒</span><span>✦ 個人色彩標記</span></div>
      <p v-if="authError" class="auth-error">{{ authError }}</p>
      <button class="google-login" :disabled="authSubmitting" type="button" @click="signInWithGoogle"><span>G</span>{{ authSubmitting ? '正在前往 Google…' : '使用 Google 登入' }}</button>
      <div class="auth-divider"><span>或</span></div>
      <button class="guest-login" type="button" @click="startGuestMode">訪客試玩</button>
      <p class="guest-note">訪客資料只會保存在此裝置，不會同步給其他人。</p>
    </section>
  </main>
  <main v-else class="calendar-app" :class="{ 'calendar-app--dark': theme === 'dark' }">
    <header class="topbar">
      <router-link v-if="showBackButton" class="back" to="/" aria-label="回到工具首頁">←</router-link>
      <div class="brand">
        <img src="/icons/icon-180.png" alt="" aria-hidden="true" />
        <h1>UsDay </h1>
      </div>
      <div class="top-actions"><button v-if="activeTab !== 'wishlist'" class="add-button" type="button" @click="openComposer(selectedDate, activeTab === 'anniversaries' ? 'anniversary' : 'together')">＋ <span>新增</span></button></div>
    </header>

    <section v-if="pairingReady && !calendarId" class="pairing-card">
      <p class="eyebrow">PAIR YOUR CALENDAR</p>
      <h2>建立兩人的共享日曆</h2>
      <p>建立後把邀請碼傳給對方；對方使用自己的 Google 帳號登入並輸入邀請碼後，就會看到同一份行程。</p>
      <div v-if="createdInviteCode" class="invite-result"><span>邀請碼</span><strong>{{ createdInviteCode }}</strong><button type="button" @click="copyInviteCode">複製</button></div>
      <button v-else class="save" type="button" @click="createCalendar">建立並取得邀請碼</button>
      <div v-if="!createdInviteCode" class="join-form"><span>已有對方的邀請碼？</span><div><input v-model.trim="joinCode" maxlength="8" placeholder="輸入邀請碼" /><button type="button" @click="joinCalendar">加入</button></div></div>
      <p v-if="pairingError" class="auth-error">{{ pairingError }}</p>
    </section>

    <template v-else-if="calendarReady">
    <Transition name="tab-switch" mode="out-in">
    <div :key="activeTab" class="tab-panel">
    <section v-if="activeTab === 'anniversaries'" class="hero-card">
      <p class="eyebrow">下一個重要日子</p>
      <template v-if="nextAnniversary">
        <h2>{{ nextAnniversary.title }}</h2>
        <p class="countdown">{{ daysUntilEvent(nextAnniversary) === 0 ? '就是今天！' : `還有 ${daysUntilEvent(nextAnniversary)} 天` }}</p>
      </template>
      <p v-else class="empty-copy">新增一個紀念日，讓重要的日子不被忘記。</p>
      <button type="button" class="text-button" @click="openComposer(todayKey, 'anniversary')">新增紀念日 →</button>
    </section>

    <section v-if="activeTab === 'anniversaries'" class="agenda anniversary-page">
      <div class="section-heading"><div><p class="eyebrow">MEMORIES</p><h2>紀念日</h2></div><button type="button" class="small-add" @click="openComposer(todayKey, 'anniversary')">＋</button></div>
      <div v-if="anniversaries.length" class="event-list">
        <article v-for="event in anniversaries" :key="event.id" class="event-row anniversary">
          <div class="event-mark" /><div class="event-detail"><p>{{ event.title }}</p><span>{{ eventDateText(event) }} · 還有 {{ Math.max(daysUntilEvent(event), 0) }} 天</span></div>
          <button type="button" class="delete" @click="deleteConfirmId = event.id">×</button>
        </article>
      </div>
      <button v-else class="empty-day" type="button" @click="openComposer(todayKey, 'anniversary')">還沒有紀念日，點此新增 ✦</button>
    </section>

    <template v-if="activeTab === 'home'">
    <section class="calendar-card" aria-label="月曆">
      <div class="month-heading">
        <button type="button" aria-label="上個月" @click="moveMonth(-1)">‹</button>
        <h2>{{ monthLabel }}</h2>
        <button type="button" aria-label="下個月" @click="moveMonth(1)">›</button>
      </div>
      <div class="weekdays"><span v-for="day in weekdays" :key="day">{{ day }}</span></div>
      <div class="days-grid">
        <button
          v-for="day in calendarDays"
          :key="day.key"
          class="day-cell"
          :class="{ muted: !day.inMonth, selected: day.key === selectedDate, today: day.key === todayKey, holiday: holidayFor(day.key) }"
          type="button"
          @click="selectDate(day.key)"
        >
          <span class="date-number">{{ day.day }}</span>
          <span v-if="holidayLabelFor(day.key)" class="holiday-name">{{ holidayLabelFor(day.key) }}</span>
          <span v-if="eventsFor(day.key).length" class="event-bars" :class="{ 'event-bars--scrollable': eventsFor(day.key).length > 2 }">
            <i v-for="event in eventsFor(day.key)" :key="event.id" :class="event.kind" :style="eventBarStyle(event, day.key)">{{ event.title }}</i>
          </span>
          <span v-if="stickersFor(day.key).length" class="day-stickers" aria-label="當日貼圖">
            <span
              v-for="(sticker, index) in stickersFor(day.key)"
              :key="`${sticker.id}-${stickerRevealVersion}`"
              class="calendar-sticker"
              :class="{ selected: selectedStickerId === sticker.id, 'stickers-hidden': stickersHidden, 'stickers-revealing': !stickersHidden }"
              :style="stickerStyle(sticker, index)"
              role="button"
              tabindex="0"
              :aria-label="`${day.key} 的照片貼圖`"
              @click.stop="selectSticker(sticker)"
              @keydown.enter.stop="selectSticker(sticker)"
              @pointerdown.stop="beginStickerDrag($event, sticker)"
            ><img :src="stickerImageUrl(sticker)" alt="" @error="retryStickerImage" /></span>
          </span>
          <b v-if="eventsFor(day.key).length > 2" class="event-more">+{{ eventsFor(day.key).length - 2 }}</b>
        </button>
      </div>
    </section>

    <section class="agenda">
      <div class="section-heading">
        <div><p class="eyebrow">SELECTED DAY</p><h2>{{ selectedDateLabel }}</h2></div>
        <div class="agenda-actions"><button v-if="selectedSticker" class="small-remove-sticker" type="button" @click="stickerDeleteConfirm = true">移除</button><button class="small-sticker" :disabled="selectedDateHasSticker" :title="selectedDateHasSticker ? '每一天只能放一張貼圖' : undefined" type="button" @click="openStickerComposer(selectedDate)">＋ 貼圖</button><button type="button" class="small-add" @click="openComposer(selectedDate)">＋</button></div>
      </div>
      <div v-if="selectedHoliday" class="holiday-banner">🇹🇼 {{ selectedHoliday }} · 政府機關放假日</div>
      <div v-if="selectedEvents.length" class="event-list">
        <article v-for="event in selectedEvents" :key="event.id" class="event-row event-row--editable" :class="event.kind" :style="eventRowStyle(event.kind, event.ownerId)" role="button" tabindex="0" @click="openEventEditor(event)" @keydown.enter="openEventEditor(event)" @keydown.space.prevent="openEventEditor(event)">
          <div class="event-mark" />
          <div class="event-detail"><p>{{ event.title }}</p><span>{{ kindLabel(event) }} · {{ eventDateText(event) }} · {{ event.allDay ? '全天' : eventTimeText(event) }}</span></div>
          <button type="button" class="delete" :aria-label="`刪除 ${event.title}`" @click.stop="deleteConfirmId = event.id">×</button>
        </article>
      </div>
      <button v-else class="empty-day" type="button" @click="openComposer(selectedDate)">這天還沒有安排，點此新增 ✦</button>
    </section>

    <p class="local-note">{{ guestMode ? '訪客試玩資料只儲存在這台裝置。' : '行程會同步儲存在你們共同的日曆中。' }}</p>
    </template>

    <section v-if="activeTab === 'settings'" class="settings-page">
      <form class="settings-card" @focusin="lockSettingsScroll" @focusout="unlockSettingsScrollIfNeeded" @submit.prevent="saveProfile">
        <p class="eyebrow">SETTINGS</p><h2>設定</h2>
        <p class="profile-copy">名稱、生日與顏色會顯示在行程上。</p>
        <p v-if="profileSaveError" class="profile-save-error" role="alert">{{ profileSaveError }}</p>
        <div class="profile-row">
          <label>名稱<input v-model.trim="profile.mineName" maxlength="12" required /></label>
          <label>生日<input v-model="profile.birthday" required type="date" /></label>
          <label>顏色<input v-model="profile.mineColor" type="color" /></label>
        </div>
        <div v-if="partnerMember" class="profile-row">
          <label>名稱<input :value="partnerMember.name" disabled /></label>
          <label>生日<input :value="partnerMember.birthday ?? ''" disabled type="date" /></label>
          <label>顏色<input :value="partnerMember.color" disabled type="color" /></label>
        </div>
        <label class="anniversary-color">紀念日顏色<input v-model="profile.anniversaryColor" type="color" /></label>
        <label class="anniversary-color">一起行程顏色<input v-model="profile.togetherColor" type="color" /></label>
        <div class="theme-setting">
          <div><strong>外觀模式</strong><span>切換淺色或深色介面</span></div>
          <button type="button" :aria-label="`切換為${theme === 'light' ? '深色' : '淺色'}模式`" @click="toggleTheme">
            <span aria-hidden="true">{{ theme === 'light' ? '🌙' : '☀️' }}</span>
            {{ theme === 'light' ? '深色模式' : '淺色模式' }}
          </button>
        </div>
        <button v-if="!guestMode && !partnerMember" class="invite-from-settings" type="button" @click="openInvite">邀請對方加入</button>
        <button class="logout-from-settings" type="button" @click="logoutConfirm = true">{{ guestMode ? '登出' : '登出目前帳號' }}</button>
        <button class="save" type="submit">儲存設定</button>
      </form>
    </section>

    <section v-if="activeTab === 'wishlist'" class="wishlist-page">
      <div class="wishlist-heading"><p class="eyebrow">WISHLIST</p><h2>我們的願望清單</h2><p>{{ pendingWishes.length ? `還有 ${pendingWishes.length} 個願望等著實現` : '把想一起完成的願望加進來吧' }}</p></div>
      <form class="wish-create" @submit.prevent="addWish">
        <div class="wish-create-fields">
          <input v-model.trim="wishDraft.title" maxlength="60" placeholder="想一起做什麼？" />
          <input v-model.trim="wishDraft.location" maxlength="200" placeholder="地址或連結（選填）" />
        </div>
        <button type="submit" :disabled="!wishDraft.title.trim()">＋ 新增</button>
      </form>
      <div class="wish-categories" aria-label="願望分類"><button v-for="category in wishCategories" :key="category.id" :class="{ active: wishDraft.category === category.id }" type="button" @click="wishDraft.category = category.id">{{ category.label }}</button></div>
      <div class="wish-list">
        <article v-for="wish in wishes" :key="wish.id" class="wish-row" :class="{ completed: wishIsCompleted(wish) }">
          <button class="wish-check" type="button" :aria-label="`${wishIsCompleted(wish) ? '標示未完成' : '標示完成'}：${wish.title}`" @click="toggleWishComplete(wish)">{{ wishIsCompleted(wish) ? '✓' : '' }}</button>
          <div class="wish-detail"><h3>{{ wish.title }}</h3><p>{{ wishCategoryLabel(wish.category) }} · {{ wishOwnerLabel(wish) }}新增<span v-if="wishIsCompleted(wish)"> · 已完成</span><span v-else-if="wish.scheduledEventId"> · 已排入行程</span></p><a v-if="wish.location" class="wish-map-link" :href="wishMapUrl(wish.location)" target="_blank" rel="noopener noreferrer">開啟地圖/連結 ↗</a></div>
          <button v-if="!wishIsCompleted(wish) && !wish.scheduledEventId" class="wish-schedule" type="button" @click="scheduleWish(wish)">排進行程</button>
          <span v-else-if="!wishIsCompleted(wish)" class="wish-scheduled">已排入 ✓</span>
          <button class="wish-delete" type="button" :aria-label="`刪除 ${wish.title}`" @click="deleteWishConfirmId = wish.id">×</button>
        </article>
      </div>
      <p class="wishlist-note">點圓圈可手動標示完成；排入行程後，日期結束便會自動完成。</p>
    </section>
    </div>
    </Transition>

    <nav class="bottom-tabs" aria-label="主要導覽">
      <button :class="{ active: activeTab === 'home' }" type="button" @click="requestTab('home')">
        <span class="tab-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="m3 10 9-7 9 7v10a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1V10Z" /></svg></span>首頁
      </button>
      <button :class="{ active: activeTab === 'anniversaries' }" type="button" @click="requestTab('anniversaries')">
        <span class="tab-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M20.8 4.6a5.5 5.5 0 0 0-7.8 0L12 5.7l-1.1-1.1a5.5 5.5 0 0 0-7.8 7.8L12 21l8.9-8.6a5.5 5.5 0 0 0-.1-7.8Z" /></svg></span>紀念日
      </button>
      <button :class="{ active: activeTab === 'wishlist' }" type="button" @click="requestTab('wishlist')"><span class="tab-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="m12 3 2.78 5.63 6.22.9-4.5 4.38 1.06 6.19L12 17.18 6.44 20.1 7.5 13.91 3 9.53l6.22-.9L12 3Z" /></svg></span>願望</button>
      <button :class="{ active: activeTab === 'settings' }" type="button" @click="requestTab('settings')">
        <span class="tab-icon" aria-hidden="true"><svg viewBox="0 0 24 24"><path d="M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8Zm8.2 4a7.9 7.9 0 0 0-.1-1.1l2-1.6-2-3.4-2.4 1a8 8 0 0 0-1.9-1.1L15.5 3h-4l-.3 2.8a8 8 0 0 0-1.9 1.1l-2.4-1-2 3.4 2 1.6a7.9 7.9 0 0 0 0 2.2l-2 1.6 2 3.4 2.4-1a8 8 0 0 0 1.9 1.1l.3 2.8h4l.3-2.8a8 8 0 0 0 1.9-1.1l2.4 1 2-3.4-2-1.6c.1-.4.1-.7.1-1.1Z" /></svg></span>設定
      </button>
    </nav>
    </template>

    <div v-if="composerOpen" class="modal-backdrop" @click.self="closeComposer">
      <form class="composer" @submit.prevent="requestEventSave">
        <div class="composer-heading"><div><p class="eyebrow">{{ editingEventId ? 'EDIT PLAN' : 'NEW PLAN' }}</p><h2>{{ editingEventId ? '編輯行程' : '新增一個約定' }}</h2></div><button type="button" @click="closeComposer">×</button></div>
        <label>名稱<input v-model.trim="draft.title" required maxlength="60" placeholder="例如：週末約會" /></label>
        <div class="field-row date-row">
          <label>開始日期<span class="date-control"><span aria-hidden="true">{{ compactDate(draft.date) }}</span><input v-model="draft.date" required type="date" aria-label="開始日期" /></span></label>
          <label>結束日期<span class="date-control"><span aria-hidden="true">{{ compactDate(draft.endDate) }}</span><input v-model="draft.endDate" :min="draft.date" required type="date" aria-label="結束日期" /></span></label>
        </div>
        <label class="check"><input v-model="draft.allDay" type="checkbox" /> 全天行程</label>
        <div class="field-row" :class="{ 'is-disabled': draft.allDay }">
          <label>開始時間
            <div class="time-picker">
              <select :value="timePart(draft.time, 0)" :disabled="draft.allDay" aria-label="開始小時" @change="setDraftTime('time', 0, $event)"><option v-for="hour in timeHours" :key="hour" :value="hour">{{ hour }}</option></select><span>:</span><select :value="timePart(draft.time, 1)" :disabled="draft.allDay" aria-label="開始分鐘" @change="setDraftTime('time', 1, $event)"><option v-for="minute in timeMinutes" :key="minute" :value="minute">{{ minute }}</option></select>
            </div>
          </label>
          <label>結束時間
            <div class="time-picker">
              <select :value="timePart(draft.endTime, 0)" :disabled="draft.allDay" aria-label="結束小時" @change="setDraftTime('endTime', 0, $event)"><option v-for="hour in endTimeHours" :key="hour" :value="hour">{{ hour }}</option></select><span>:</span><select :value="timePart(draft.endTime, 1)" :disabled="draft.allDay" aria-label="結束分鐘" @change="setDraftTime('endTime', 1, $event)"><option v-for="minute in endTimeMinutes" :key="minute" :value="minute">{{ minute }}</option></select>
            </div>
          </label>
        </div>
        <label>類型<select v-model="draft.kind"><option value="together">一起</option><option value="mine">我的行程</option><option value="partner">{{ partnerName() }}的行程</option><option value="anniversary">紀念日（每年重複）</option></select></label>
        <button class="save" type="submit">{{ editingEventId ? '儲存變更' : '儲存行程' }}</button>
      </form>
    </div>

    <div v-if="stickerComposerOpen" class="modal-backdrop" @click.self="closeStickerComposer">
      <form class="composer sticker-composer" @submit.prevent="saveSticker">
        <div class="composer-heading"><div><p class="eyebrow">PHOTO STICKER</p><h2>把回憶貼在日曆上</h2></div><button type="button" @click="closeStickerComposer">×</button></div>
        <p class="profile-copy">選擇一張照片貼到 {{ compactDate(stickerDate) }}。</p>
        <label class="sticker-upload-control">選擇照片<input accept="image/jpeg,image/png,image/webp" :disabled="stickerUploading" type="file" @change="selectStickerFile" /></label>
        <p class="sticker-upload-note">支援 JPG、PNG、WebP；單張最大 3 MB。</p>
        <p v-if="stickerError" class="profile-save-error" role="alert">{{ stickerError }}</p>
        <div v-if="stickerPreviewUrl" class="sticker-preview"><img :src="stickerPreviewUrl" alt="貼圖預覽" /></div>
        <div v-if="stickerUploading" class="sticker-processing" aria-live="polite"><span class="sticker-spinner" aria-hidden="true" /><div><strong>正在製作貼圖</strong><p>請稍候幾秒...</p></div></div>
        <button class="save" :disabled="!stickerFile || stickerUploading" type="submit">{{ stickerUploading ? '正在上傳…' : '建立貼圖' }}</button>
      </form>
    </div>

    <div v-if="profileOpen && !profileConfigured" class="modal-backdrop">
      <form class="composer profile-form" @submit.prevent="saveProfile">
        <div class="composer-heading"><div><p class="eyebrow">YOUR PAIR</p><h2>{{ profileConfigured ? '設定名稱及顏色' : '先完成個人設定' }}</h2></div><button v-if="profileConfigured" type="button" @click="saveProfile">×</button></div>
        <p class="profile-copy">請先輸入你的名稱、生日並選擇顏色</p>
        <p v-if="profileSaveError" class="profile-save-error" role="alert">{{ profileSaveError }}</p>
        <div class="profile-row"><label>名稱<input v-model.trim="profile.mineName" maxlength="12" required /></label><label>生日<input v-model="profile.birthday" required type="date" /></label><label>顏色<input v-model="profile.mineColor" type="color" /></label></div>
        <button v-if="!guestMode && calendarId && !partnerMember" class="invite-from-settings" type="button" @click="profileOpen = false; openInvite()">邀請對方加入</button>
        <button v-if="profileConfigured" class="logout-from-settings" type="button" @click="profileOpen = false; logoutConfirm = true">登出目前帳號</button>
        <button class="save" type="submit">儲存設定</button>
      </form>
    </div>

    <div v-if="inviteOpen" class="modal-backdrop" @click.self="inviteOpen = false">
      <section class="composer invite-modal">
        <div class="composer-heading"><div><p class="eyebrow">SHARE WITH YOUR PARTNER</p><h2>邀請對方加入</h2></div><button type="button" @click="inviteOpen = false">×</button></div>
        <p class="profile-copy">請把這組邀請碼傳給對方。對方登入自己的 Google 帳號後，在配對畫面輸入即可。</p>
        <div class="invite-result"><span>邀請碼</span><strong>{{ activeInviteCode }}</strong><button type="button" @click="copyInviteCode">複製</button></div>
      </section>
    </div>

    <div v-if="logoutConfirm" class="modal-backdrop" @click.self="logoutConfirm = false">
      <section class="composer confirm-modal">
        <p class="eyebrow">SIGN OUT</p><br>
        <p class="profile-copy">{{ guestMode ? '結束後會回到登入頁；試玩資料仍會保留在這台裝置。' : '登出後需要再次使用 Google 帳號登入才能查看行程。' }}</p>
        <div class="confirm-actions"><button type="button" @click="logoutConfirm = false">取消</button><button class="confirm-logout" type="button" @click="logout">確認登出</button></div>
      </section>
    </div>

    <div v-if="deleteConfirmId" class="modal-backdrop" @click.self="deleteConfirmId = ''">
      <section class="composer confirm-modal">
        <p class="eyebrow">DELETE EVENT</p><h2>刪除這個行程？</h2>
        <div class="confirm-actions"><button type="button" @click="deleteConfirmId = ''">取消</button><button class="confirm-logout" type="button" @click="confirmRemoveEvent">確認刪除</button></div>
      </section>
    </div>

    <div v-if="deleteWishConfirmId" class="modal-backdrop" @click.self="deleteWishConfirmId = ''">
      <section class="composer confirm-modal">
        <p class="eyebrow">DELETE WISH</p><h2>確定刪除？</h2>
        <div class="confirm-actions"><button type="button" @click="deleteWishConfirmId = ''">取消</button><button class="confirm-logout" type="button" @click="confirmRemoveWish">確認刪除</button></div>
      </section>
    </div>

    <div v-if="stickerDeleteConfirm" class="modal-backdrop" @click.self="stickerDeleteConfirm = false">
      <section class="composer confirm-modal">
        <p class="eyebrow">REMOVE STICKER</p>
        <p class="profile-copy">移除這張貼圖？</p>
        <div class="confirm-actions"><button type="button" @click="stickerDeleteConfirm = false">取消</button><button class="confirm-logout" type="button" @click="confirmRemoveSticker">確認移除</button></div>
      </section>
    </div>

    <div v-if="eventSaveConfirm" class="modal-backdrop" @click.self="eventSaveConfirm = false">
      <section class="composer confirm-modal">
        <p class="eyebrow">SAVE CHANGES</p><h2>確認儲存變更？</h2>
        <p class="profile-copy">更新後會同步套用到這筆行程。</p>
        <div class="confirm-actions"><button type="button" @click="eventSaveConfirm = false">繼續編輯</button><button class="confirm-logout" type="button" @click="confirmEventSave">確認儲存</button></div>
      </section>
    </div>

    <div v-if="unsavedProfileConfirm" class="modal-backdrop" @click.self="unsavedProfileConfirm = false">
      <section class="composer confirm-modal">
        <p class="eyebrow">UNSAVED CHANGES</p><h2>設定尚未儲存</h2>
        <p class="profile-copy">你修改的名稱或顏色還沒有同步到日曆。</p>
        <div class="confirm-actions three-actions"><button type="button" @click="unsavedProfileConfirm = false">繼續編輯</button><button type="button" @click="discardProfileAndSwitchTab">不儲存</button><button class="confirm-logout" type="button" @click="saveProfileAndSwitchTab">儲存</button></div>
      </section>
    </div>

    <div v-if="saveFailureMessage" class="modal-backdrop" @click.self="saveFailureMessage = ''">
      <section class="composer confirm-modal" role="alertdialog" aria-modal="true" aria-labelledby="save-failure-title">
        <p class="eyebrow">SAVE FAILED</p><h2 id="save-failure-title">儲存失敗</h2>
        <p class="profile-copy">{{ saveFailureMessage }}</p>
        <div class="confirm-actions"><button class="confirm-logout" type="button" @click="saveFailureMessage = ''">我知道了</button></div>
      </section>
    </div>
  </main>
  </Transition>
</template>

<script setup lang="ts">
import { taiwanHolidayLabel, taiwanHolidayName } from '@/data/taiwanHolidays'
import { auth, db, googleLogin, logout as firebaseLogout } from '@/firebase'
import { onAuthStateChanged, type User } from 'firebase/auth'
import { arrayUnion, doc, getDoc, onSnapshot, serverTimestamp, setDoc } from 'firebase/firestore'
import { onBeforeRouteLeave } from 'vue-router'

type EventKind = 'together' | 'mine' | 'partner' | 'anniversary' | 'vacation' | 'work'
interface CoupleEvent { id: string; title: string; date: string; endDate?: string; time: string; endTime?: string; allDay: boolean; kind: EventKind; ownerId?: string; recurring?: 'yearly' }
type WishCategory = 'place' | 'food' | 'activity' | 'other'
interface CoupleWish { id: string; title: string; category: WishCategory; location?: string; ownerId?: string; scheduledEventId?: string; completed?: boolean }
interface CalendarSticker { id: string; date: string; publicId: string; sourceUrl: string; x: number; y: number; scale: number }

const weekdays = ['日', '一', '二', '三', '四', '五', '六']
const { theme, toggleTheme } = useTheme()
const showBackButton = import.meta.env.DEV
onBeforeRouteLeave((to) => {
  if (!showBackButton && to.path === '/') return false
})
const dateKey = (date: Date) => `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}-${String(date.getDate()).padStart(2, '0')}`
const todayKey = dateKey(new Date())
const selectedDate = ref(todayKey)
const displayedMonth = ref(new Date(new Date().getFullYear(), new Date().getMonth(), 1))
const composerOpen = ref(false)
const editingEventId = ref('')
const editingEvent = ref<CoupleEvent | null>(null)
const profileOpen = ref(false)
const profileConfigured = ref(false)
const calendarId = ref('')
const pairingReady = ref(false)
const createdInviteCode = ref('')
const activeInviteCode = ref('')
const inviteOpen = ref(false)
const logoutConfirm = ref(false)
const deleteConfirmId = ref('')
const deleteWishConfirmId = ref('')
const stickerDeleteConfirm = ref(false)
const eventSaveConfirm = ref(false)
const stickerComposerOpen = ref(false)
const stickerDate = ref(todayKey)
const stickerFile = ref<File | null>(null)
const stickerPreviewUrl = ref('')
const stickerError = ref('')
const stickerUploading = ref(false)
const selectedStickerId = ref('')
const stickersHidden = ref(false)
const stickerRevealVersion = ref(0)
const activeTab = ref<'home' | 'anniversaries' | 'wishlist' | 'settings'>('home')
type Tab = typeof activeTab.value
const pendingTab = ref<Tab | null>(null)
const unsavedProfileConfirm = ref(false)
const joinCode = ref('')
const pairingError = ref('')
const profileSaveError = ref('')
const saveFailureMessage = ref('')
const authReady = ref(false)
const user = ref<User | null>(null)
const guestMode = ref(false)
const authError = ref('')
const authSubmitting = ref(false)
let stopCalendarSync: (() => void) | undefined
let stopProfileSync: (() => void) | undefined
let stopAuthListener: (() => void) | undefined
let activeCalendarId = ''
let applyingRemoteData = false
let calendarSaveTimer: ReturnType<typeof setTimeout> | undefined
let calendarSaveWarningTimer: ReturnType<typeof setTimeout> | undefined
let calendarSaveInFlight = false
let calendarSaveQueued = false
let previousBodyOverflow = ''
let settingsScrollLocked = false
let settingsScrollY = 0
let previousBodyPosition = ''
let previousBodyTop = ''
let previousBodyWidth = ''
const calendarReady = ref(false)
interface CoupleProfile { mineName: string; birthday: string; partnerName: string; mineColor: string; partnerColor: string; togetherColor: string; anniversaryColor: string }
const defaultProfile = (): CoupleProfile => ({ mineName: '', birthday: '', partnerName: '對方', mineColor: '#60a5fa', partnerColor: '#a78bfa', togetherColor: '#fdba74', anniversaryColor: '#737373' })
const profile = reactive(defaultProfile())
const savedProfile = ref({ mineName: '', birthday: '', mineColor: profile.mineColor, anniversaryColor: profile.anniversaryColor, togetherColor: profile.togetherColor })
const profileHasUnsavedChanges = computed(() => profile.mineName !== savedProfile.value.mineName || profile.birthday !== savedProfile.value.birthday || profile.mineColor !== savedProfile.value.mineColor || profile.anniversaryColor !== savedProfile.value.anniversaryColor || profile.togetherColor !== savedProfile.value.togetherColor)
const freshDraft = (date = todayKey, kind: EventKind = 'together'): Omit<CoupleEvent, 'id'> => ({ title: '', date, endDate: date, time: '08:00', endTime: '20:00', allDay: false, kind })
const draft = reactive(freshDraft())
const timeHours = Array.from({ length: 24 }, (_, hour) => String(hour).padStart(2, '0'))
const endTimeHours = [...timeHours, '24']
const timeMinutes = Array.from({ length: 60 }, (_, minute) => String(minute).padStart(2, '0'))
const endTimeMinutes = computed(() => timePart(draft.endTime, 0) === '24' ? ['00'] : timeMinutes)
watch(() => draft.date, startDate => {
  if (!draft.endDate || draft.endDate < startDate) draft.endDate = startDate
})

const events = ref<CoupleEvent[]>([])
const wishes = ref<CoupleWish[]>([])
const stickers = ref<CalendarSticker[]>([])
const wishDraft = reactive<{ title: string; location: string; category: WishCategory }>({ title: '', location: '', category: 'place' })
const wishCategories: { id: WishCategory; label: string }[] = [
  { id: 'place', label: '想去的地方' }, { id: 'food', label: '想吃的' }, { id: 'activity', label: '想做的事' }, { id: 'other', label: '其他' }
]
let schedulingWishId = ''
interface CalendarMember { name: string; color: string; birthday?: string }
const members = ref<Record<string, CalendarMember>>({})
const guestStorageKey = 'usday-guest-calendar'
const cloudinaryCloudName = import.meta.env.VITE_CLOUDINARY_CLOUD_NAME
const cloudinaryUploadPreset = import.meta.env.VITE_CLOUDINARY_UPLOAD_PRESET
const currentMemberId = computed(() => user.value?.uid ?? (guestMode.value ? 'local-guest' : ''))
const partnerMember = computed(() => Object.entries(members.value).find(([id]) => id !== currentMemberId.value)?.[1] ?? null)
const pendingWishes = computed(() => wishes.value.filter(wish => !wishIsCompleted(wish)))
const selectedSticker = computed(() => stickers.value.find(sticker => sticker.id === selectedStickerId.value && sticker.date === selectedDate.value) ?? null)
const selectedDateHasSticker = computed(() => stickersFor(selectedDate.value).length > 0)

const monthLabel = computed(() => new Intl.DateTimeFormat('zh-TW', { year: 'numeric', month: 'long' }).format(displayedMonth.value))
const calendarDays = computed(() => {
  const first = new Date(displayedMonth.value.getFullYear(), displayedMonth.value.getMonth(), 1)
  const start = new Date(first); start.setDate(first.getDate() - first.getDay())
  return Array.from({ length: 42 }, (_, index) => {
    const date = new Date(start); date.setDate(start.getDate() + index)
    return { key: dateKey(date), day: date.getDate(), inMonth: date.getMonth() === displayedMonth.value.getMonth() }
  })
})
const selectedEvents = computed(() => eventsFor(selectedDate.value).sort((a, b) => a.allDay === b.allDay ? a.time.localeCompare(b.time) : a.allDay ? -1 : 1))
const selectedDateLabel = computed(() => new Intl.DateTimeFormat('zh-TW', { month: 'long', day: 'numeric', weekday: 'long' }).format(new Date(`${selectedDate.value}T12:00:00`)))
const selectedHoliday = computed(() => taiwanHolidayName(selectedDate.value))
function repeatsYearly(event: CoupleEvent) { return event.recurring === 'yearly' || event.kind === 'anniversary' }
function nextOccurrenceDate(event: CoupleEvent) {
  if (!repeatsYearly(event)) return event.date
  const year = Number(todayKey.slice(0, 4))
  const thisYear = `${year}-${event.date.slice(5)}`
  return thisYear >= todayKey ? thisYear : `${year + 1}-${event.date.slice(5)}`
}
const nextAnniversary = computed(() => events.value.filter(event => event.kind === 'anniversary').sort((a, b) => nextOccurrenceDate(a).localeCompare(nextOccurrenceDate(b)))[0])
const anniversaries = computed(() => events.value.filter(event => event.kind === 'anniversary').sort((a, b) => a.date.localeCompare(b.date)))

function eventsFor(key: string) { return events.value.filter(event => repeatsYearly(event) ? key.slice(5) === event.date.slice(5) : key >= event.date && key <= (event.endDate ?? event.date)) }
function stickersFor(key: string) { return stickers.value.filter(sticker => sticker.date === key) }
function stickerImageUrl(sticker: CalendarSticker) {
  return backgroundRemovedUrl(sticker.sourceUrl)
}
function backgroundRemovedUrl(sourceUrl: string) { return sourceUrl.replace('/image/upload/', '/image/upload/e_background_removal/f_auto,q_auto/') }
function stickerStyle(sticker: CalendarSticker, index = 0) {
  return { left: `${sticker.x}%`, top: `${sticker.y}%`, '--sticker-scale': sticker.scale, '--sticker-delay': `${index * 55}ms` }
}
function selectSticker(sticker: CalendarSticker) {
  selectedStickerId.value = sticker.id
  selectedDate.value = sticker.date
}
function selectDate(date: string) {
  selectedDate.value = date
  selectedStickerId.value = ''
}
function retryStickerImage(event: Event) {
  const image = event.currentTarget as HTMLImageElement
  const retries = Number(image.dataset.retries ?? '0')
  if (retries >= 6) return
  image.dataset.retries = String(retries + 1)
  window.setTimeout(() => { image.src = `${image.src.split('?')[0]}?retry=${Date.now()}` }, 1500)
}
let stickerDragTarget: HTMLElement | null = null
let draggingStickerId = ''
let stickerDragChanged = false
function beginStickerDrag(event: PointerEvent, sticker: CalendarSticker) {
  const target = (event.currentTarget as HTMLElement).closest('.day-cell') as HTMLElement | null
  if (!target) return
  event.preventDefault()
  selectSticker(sticker)
  stickerDragTarget = target
  draggingStickerId = sticker.id
  stickerDragChanged = false
  ;(event.currentTarget as HTMLElement).setPointerCapture?.(event.pointerId)
}
function moveSticker(event: PointerEvent) {
  if (!draggingStickerId || !stickerDragTarget) return
  const sticker = stickers.value.find(item => item.id === draggingStickerId)
  if (!sticker) return
  const rect = stickerDragTarget.getBoundingClientRect()
  sticker.x = Math.min(88, Math.max(12, ((event.clientX - rect.left) / rect.width) * 100))
  sticker.y = Math.min(80, Math.max(28, ((event.clientY - rect.top) / rect.height) * 100))
  stickerDragChanged = true
}
function stopStickerDrag() {
  const shouldSave = Boolean(draggingStickerId && stickerDragChanged)
  draggingStickerId = ''
  stickerDragTarget = null
  stickerDragChanged = false
  if (shouldSave) requestCalendarSave()
}
let stickerScrollTimer: ReturnType<typeof setTimeout> | undefined
function handleStickerScroll() {
  stickersHidden.value = true
  if (stickerScrollTimer) clearTimeout(stickerScrollTimer)
  stickerScrollTimer = setTimeout(() => {
    stickersHidden.value = false
    stickerRevealVersion.value += 1
  }, 160)
}
function removeSelectedSticker() {
  if (!selectedSticker.value) return
  stickers.value = stickers.value.filter(sticker => sticker.id !== selectedSticker.value?.id)
  selectedStickerId.value = ''
  requestCalendarSave()
}
function confirmRemoveSticker() {
  stickerDeleteConfirm.value = false
  removeSelectedSticker()
}
function clearStickerDraft() {
  if (stickerPreviewUrl.value) URL.revokeObjectURL(stickerPreviewUrl.value)
  stickerPreviewUrl.value = ''
  stickerFile.value = null
  stickerError.value = ''
}
function openStickerComposer(date: string) {
  if (stickersFor(date).length) return
  clearStickerDraft()
  stickerDate.value = date
  stickerComposerOpen.value = true
}
function closeStickerComposer() {
  if (stickerUploading.value) return
  stickerComposerOpen.value = false
  clearStickerDraft()
}
function selectStickerFile(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  stickerError.value = ''
  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    stickerError.value = '請選擇 JPG、PNG 或 WebP 圖片。'
    return
  }
  if (file.size > 3 * 1024 * 1024) {
    stickerError.value = '圖片超過 3 MB，請先壓縮後再上傳。'
    return
  }
  if (stickerPreviewUrl.value) URL.revokeObjectURL(stickerPreviewUrl.value)
  stickerFile.value = file
  stickerPreviewUrl.value = URL.createObjectURL(file)
}
function waitForBackgroundRemoval(sourceUrl: string, attempt = 0): Promise<void> {
  return new Promise((resolve, reject) => {
    const image = new Image()
    image.onload = () => resolve()
    image.onerror = () => {
      if (attempt >= 12) {
        reject(new Error('去背處理時間較長，請稍後再試一次。'))
        return
      }
      window.setTimeout(() => { void waitForBackgroundRemoval(sourceUrl, attempt + 1).then(resolve).catch(reject) }, 1500)
    }
    image.src = `${backgroundRemovedUrl(sourceUrl)}?processing=${Date.now()}`
  })
}
async function saveSticker() {
  if (!stickerFile.value || stickerUploading.value) return
  if (stickersFor(stickerDate.value).length) {
    stickerError.value = '這一天已有貼圖，每一天只能放一張。'
    return
  }
  if (!cloudinaryCloudName || !cloudinaryUploadPreset) {
    stickerError.value = '尚未設定 Cloudinary 上傳資訊，請重新啟動網站後再試。'
    return
  }
  stickerUploading.value = true
  stickerError.value = ''
  try {
    const body = new FormData()
    body.append('file', stickerFile.value)
    body.append('upload_preset', cloudinaryUploadPreset)
    const response = await fetch(`https://api.cloudinary.com/v1_1/${cloudinaryCloudName}/image/upload`, { method: 'POST', body })
    const result = await response.json() as { public_id?: string; secure_url?: string; error?: { message?: string } }
    if (!response.ok || !result.public_id || !result.secure_url) throw new Error(result.error?.message ?? '照片上傳失敗')
    await waitForBackgroundRemoval(result.secure_url)
    const sticker: CalendarSticker = { id: crypto.randomUUID(), date: stickerDate.value, publicId: result.public_id, sourceUrl: result.secure_url, x: 50, y: 54, scale: 1 }
    stickers.value.push(sticker)
    selectedStickerId.value = sticker.id
    selectedDate.value = sticker.date
    requestCalendarSave()
    stickerComposerOpen.value = false
    clearStickerDraft()
  } catch (error) {
    console.error('[UsDay] Unable to upload sticker:', error)
    stickerError.value = error instanceof Error ? `上傳失敗：${error.message}` : '上傳失敗，請確認網路後再試。'
  } finally {
    stickerUploading.value = false
  }
}
const eventLanesByWeek = computed(() => {
  const lanesByWeek = new Map<string, Map<string, number>>()

  for (let index = 0; index < calendarDays.value.length; index += 7) {
    const week = calendarDays.value.slice(index, index + 7)
    const occupiedDatesByLane: Set<string>[] = []
    const lanes = new Map<string, number>()

    // Keep creation order as the visual priority, then reserve the chosen lane
    // for every day an event occupies in this calendar week.
    for (const event of events.value) {
      const occupiedDates = week.filter(day => eventsFor(day.key).some(candidate => candidate.id === event.id)).map(day => day.key)
      if (!occupiedDates.length) continue

      let lane = occupiedDatesByLane.findIndex(dates => occupiedDates.every(date => !dates.has(date)))
      if (lane === -1) {
        lane = occupiedDatesByLane.length
        occupiedDatesByLane.push(new Set())
      }
      occupiedDates.forEach(date => occupiedDatesByLane[lane].add(date))
      lanes.set(event.id, lane)
    }

    lanesByWeek.set(week[0].key, lanes)
  }

  return lanesByWeek
})
function weekStartKey(key: string) {
  const date = new Date(`${key}T12:00:00`)
  date.setDate(date.getDate() - date.getDay())
  return dateKey(date)
}
function eventLane(event: CoupleEvent, key: string) { return eventLanesByWeek.value.get(weekStartKey(key))?.get(event.id) ?? 0 }
function holidayFor(key: string) { return taiwanHolidayName(key) }
function holidayLabelFor(key: string) { return taiwanHolidayLabel(key) }
function moveMonth(amount: number) { displayedMonth.value = new Date(displayedMonth.value.getFullYear(), displayedMonth.value.getMonth() + amount, 1) }
function daysUntil(key: string) { return Math.ceil((new Date(`${key}T00:00:00`).getTime() - new Date(`${todayKey}T00:00:00`).getTime()) / 86400000) }
function daysUntilEvent(event: CoupleEvent) { return daysUntil(nextOccurrenceDate(event)) }
function partnerName() { return partnerMember.value?.name ?? '對方' }
function kindLabel(event: CoupleEvent) {
  if (event.kind === 'together') return '一起'
  if (event.kind === 'anniversary') return '紀念日'
  if (event.kind === 'partner') return `${partnerName()}的行程`
  if (event.kind === 'vacation') return '休假'
  if (event.kind === 'work') return '上班'

  // Both people save their own personal plans as `mine`. Use the event owner
  // instead of the viewer's profile so a partner's plan keeps their name.
  return `${members.value[event.ownerId ?? '']?.name ?? profile.mineName}的行程`
}
function eventColor(kind: EventKind, ownerId?: string) {
  if (kind === 'together') return profile.togetherColor
  if (kind === 'anniversary') return profile.anniversaryColor
  return members.value[ownerId ?? currentMemberId.value]?.color ?? profile.mineColor
}
function eventStyle(kind: EventKind, ownerId?: string) { const color = eventColor(kind, ownerId); return { backgroundColor: `${color}40`, color } }
function eventBarStyle(event: CoupleEvent, key: string) {
  const start = repeatsYearly(event) ? key : event.date
  const end = repeatsYearly(event) ? key : event.endDate ?? event.date
  const weekday = new Date(`${key}T12:00:00`).getDay()
  const begins = key === start || weekday === 0
  const ends = key === end || weekday === 6
  return {
    ...eventStyle(event.kind, event.ownerId),
    '--event-lane': eventLane(event, key),
    '--event-row': eventLane(event, key) + 1,
    '--event-start-radius': begins ? '4px' : '0',
    '--event-end-radius': ends ? '4px' : '0',
    '--event-left-bleed': begins ? '0px' : '1px',
    '--event-right-bleed': ends ? '0px' : '1px',
    '--event-offset': begins ? '0px' : '-1px',
  }
}
function eventDateText(event: CoupleEvent) {
  if (repeatsYearly(event)) return `${event.date.slice(5).replace('-', '/')} 每年`
  const end = event.endDate ?? event.date
  return end === event.date ? event.date.slice(5).replace('-', '/') : `${event.date.slice(5).replace('-', '/')}–${end.slice(5).replace('-', '/')}`
}
function eventTimeText(event: CoupleEvent) { return event.endTime ? `${event.time}–${event.endTime}` : event.time }
function eventRowStyle(kind: EventKind, ownerId?: string) { return { '--event-color': eventColor(kind, ownerId) } }
function wishCategoryLabel(category: WishCategory) { return ({ place: '想去的地方', food: '想吃的', activity: '想做的事', other: '其他願望' })[category] }
function wishOwnerLabel(wish: CoupleWish) { return (members.value[wish.ownerId ?? '']?.name ?? profile.mineName) || '我' }
function wishMapUrl(location: string) {
  const value = location.trim()
  if (/^https?:\/\//i.test(value)) return value
  return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(value)}`
}
function scheduledEvent(wish: CoupleWish) { return events.value.find(event => event.id === wish.scheduledEventId) }
function wishIsCompleted(wish: CoupleWish) {
  if (wish.completed) return true
  const event = scheduledEvent(wish)
  return Boolean(event && todayKey > (event.endDate ?? event.date))
}
function addWish() {
  if (!wishDraft.title) return
  wishes.value.unshift({
    id: crypto.randomUUID(),
    title: wishDraft.title,
    category: wishDraft.category,
    ownerId: currentMemberId.value,
    ...(wishDraft.location ? { location: wishDraft.location } : {}),
  })
  wishDraft.title = ''
  wishDraft.location = ''
  requestCalendarSave()
}
function toggleWishComplete(wish: CoupleWish) {
  wish.completed = !wishIsCompleted(wish)
  requestCalendarSave()
}
function removeWish(id: string) {
  wishes.value = wishes.value.filter(wish => wish.id !== id)
  requestCalendarSave()
}
function confirmRemoveWish() {
  if (deleteWishConfirmId.value) removeWish(deleteWishConfirmId.value)
  deleteWishConfirmId.value = ''
}
function scheduleWish(wish: CoupleWish) {
  openComposer(todayKey, 'together')
  draft.title = wish.title
  schedulingWishId = wish.id
}
function birthdayEvent(): CoupleEvent | null {
  if (!currentMemberId.value || !profile.mineName.trim() || !profile.birthday) return null
  return { id: `birthday-${currentMemberId.value}`, title: `${profile.mineName}生日`, date: profile.birthday, endDate: profile.birthday, time: '00:00', allDay: true, kind: 'anniversary', ownerId: currentMemberId.value, recurring: 'yearly' }
}
function isSameBirthdayEvent(existing: CoupleEvent, birthday: CoupleEvent) {
  return existing.id === birthday.id
    && existing.title === birthday.title
    && existing.date === birthday.date
    && (existing.endDate ?? existing.date) === birthday.date
    && existing.time === birthday.time
    && existing.allDay === birthday.allDay
    && existing.kind === birthday.kind
    && existing.ownerId === birthday.ownerId
    && existing.recurring === birthday.recurring
}
function syncBirthdayEvent() {
  const birthday = birthdayEvent()
  if (!birthday || !calendarId.value) return false
  const existingIndex = events.value.findIndex(event => event.id === birthday.id)
  if (existingIndex === -1) { events.value.push(birthday); return true }
  if (!isSameBirthdayEvent(events.value[existingIndex], birthday)) { events.value.splice(existingIndex, 1, birthday); return true }
  return false
}
async function saveProfile() {
  if (!profile.mineName.trim() || !profile.birthday) return false
  profileSaveError.value = ''
  // This value belongs to the shared calendar, not the personal profile.
  // Keep a local copy while the personal-profile snapshot is received.
  const togetherColor = profile.togetherColor
  const anniversaryColor = profile.anniversaryColor
  const own = { name: profile.mineName, birthday: profile.birthday, color: profile.mineColor, anniversaryColor: profile.anniversaryColor }
  try {
    if (guestMode.value) {
      members.value = { [currentMemberId.value]: own }
      syncBirthdayEvent()
      saveGuestCalendar()
    } else {
      if (!user.value) return false
      await setDoc(doc(db, 'coupleProfiles', user.value.uid), { profile: own, updatedAt: serverTimestamp() }, { merge: true })
      if (calendarId.value) await setDoc(doc(db, 'coupleCalendars', calendarId.value), { members: { [user.value.uid]: own }, togetherColor, anniversaryColor, updatedAt: serverTimestamp() }, { merge: true })
      if (syncBirthdayEvent()) requestCalendarSave()
    }
    profileConfigured.value = true
    profileOpen.value = false
    profile.togetherColor = togetherColor
    savedProfile.value = { mineName: own.name, birthday: own.birthday, mineColor: own.color, anniversaryColor: own.anniversaryColor, togetherColor }
    return true
  } catch (error: any) {
    console.error('[UsDay] Unable to save profile:', error)
    profileSaveError.value = error?.code === 'resource-exhausted'
      ? '目前同步額度已滿，設定尚未儲存；請稍後再試。'
      : '設定儲存失敗，請確認網路後再試。'
    showSaveFailure(error)
    return false
  }
}
function requestTab(tab: Tab) {
  if (tab === activeTab.value) return
  if (activeTab.value === 'settings' && profileHasUnsavedChanges.value) {
    pendingTab.value = tab
    unsavedProfileConfirm.value = true
    return
  }
  activeTab.value = tab
}
function discardProfileAndSwitchTab() {
  profile.mineName = savedProfile.value.mineName
  profile.birthday = savedProfile.value.birthday
  profile.mineColor = savedProfile.value.mineColor
  profile.anniversaryColor = savedProfile.value.anniversaryColor
  profile.togetherColor = savedProfile.value.togetherColor
  if (pendingTab.value) activeTab.value = pendingTab.value
  pendingTab.value = null
  unsavedProfileConfirm.value = false
}
async function saveProfileAndSwitchTab() {
  if (!profile.mineName.trim() || !profile.birthday) return
  if (!await saveProfile()) return
  if (pendingTab.value) activeTab.value = pendingTab.value
  pendingTab.value = null
  unsavedProfileConfirm.value = false
}
function openComposer(date: string, kind: EventKind = 'together') {
  schedulingWishId = ''
  editingEventId.value = ''
  editingEvent.value = null
  Object.assign(draft, freshDraft(date, kind))
  composerOpen.value = true
}
function openEventEditor(event: CoupleEvent) {
  schedulingWishId = ''
  editingEventId.value = event.id
  editingEvent.value = event
  Object.assign(draft, freshDraft(event.date, event.kind), {
    title: event.title,
    endDate: event.endDate ?? event.date,
    time: event.time,
    endTime: event.endTime ?? event.time,
    allDay: event.allDay,
  })
  composerOpen.value = true
}
function closeComposer() {
  composerOpen.value = false
  eventSaveConfirm.value = false
  editingEventId.value = ''
  editingEvent.value = null
}
const hasOpenModal = computed(() => composerOpen.value
  || stickerComposerOpen.value
  || (profileOpen.value && !profileConfigured.value)
  || inviteOpen.value
  || logoutConfirm.value
  || Boolean(deleteConfirmId.value)
  || Boolean(deleteWishConfirmId.value)
  || stickerDeleteConfirm.value
  || eventSaveConfirm.value
  || unsavedProfileConfirm.value
  || Boolean(saveFailureMessage.value))
watch(hasOpenModal, isOpen => {
  if (isOpen) {
    previousBodyOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
  } else {
    document.body.style.overflow = previousBodyOverflow
  }
})
function lockSettingsScroll() {
  // Mobile Safari can pass a drag on a focused field through to the document.
  // Fixing the body keeps the settings behind the keyboard in place.
  if (settingsScrollLocked || hasOpenModal.value) return
  settingsScrollLocked = true
  settingsScrollY = window.scrollY
  previousBodyPosition = document.body.style.position
  previousBodyTop = document.body.style.top
  previousBodyWidth = document.body.style.width
  document.body.style.position = 'fixed'
  document.body.style.top = `-${settingsScrollY}px`
  document.body.style.width = '100%'
}
function unlockSettingsScroll() {
  if (!settingsScrollLocked) return
  settingsScrollLocked = false
  document.body.style.position = previousBodyPosition
  document.body.style.top = previousBodyTop
  document.body.style.width = previousBodyWidth
  window.scrollTo(0, settingsScrollY)
}
function unlockSettingsScrollIfNeeded() {
  window.setTimeout(() => {
    const settings = document.querySelector('.settings-card')
    if (!settings?.contains(document.activeElement)) unlockSettingsScroll()
  })
}
function timePart(value: string | undefined, index: 0 | 1) {
  return (value ?? '00:00').split(':')[index] ?? '00'
}
function compactDate(value: string | undefined) {
  const [year, month, day] = (value ?? '').split('-')
  return year && month && day ? `${year}/${month}/${day}` : '選擇日期'
}
function setDraftTime(field: 'time' | 'endTime', index: 0 | 1, event: Event) {
  const parts = (draft[field] ?? '00:00').split(':')
  parts[index] = (event.target as HTMLSelectElement).value
  if (field === 'endTime' && parts[0] === '24') parts[1] = '00'
  draft[field] = `${parts[0]}:${parts[1]}`
  if (draft.date === draft.endDate && draft.endTime && draft.endTime < draft.time) draft.endTime = draft.time
}
function requestEventSave() {
  if (editingEventId.value) eventSaveConfirm.value = true
  else saveEvent()
}
function confirmEventSave() {
  eventSaveConfirm.value = false
  saveEvent()
}
function saveEvent() {
  if (!draft.endDate || draft.endDate < draft.date) draft.endDate = draft.date
  const event: CoupleEvent = { ...draft, id: editingEventId.value || crypto.randomUUID() }
  if (draft.kind === 'anniversary') {
    event.endDate = event.date
    event.recurring = 'yearly'
  }
  if (draft.kind !== 'together' && draft.kind !== 'anniversary') event.ownerId = editingEvent.value?.kind === draft.kind ? editingEvent.value.ownerId : currentMemberId.value
  const existingIndex = events.value.findIndex(item => item.id === event.id)
  if (existingIndex === -1) events.value.push(event)
  else events.value.splice(existingIndex, 1, event)
  const scheduledWish = wishes.value.find(wish => wish.id === schedulingWishId)
  if (scheduledWish) scheduledWish.scheduledEventId = event.id
  schedulingWishId = ''
  requestCalendarSave()
  selectedDate.value = draft.date; displayedMonth.value = new Date(`${draft.date}T12:00:00`); closeComposer()
}
function removeEvent(id: string) {
  events.value = events.value.filter(event => event.id !== id)
  wishes.value.forEach(wish => {
    if (wish.scheduledEventId === id) delete wish.scheduledEventId
  })
  requestCalendarSave()
}
function confirmRemoveEvent() { if (deleteConfirmId.value) removeEvent(deleteConfirmId.value); deleteConfirmId.value = '' }

function calendarDoc() { return calendarId.value ? doc(db, 'coupleCalendars', calendarId.value) : null }
function firestoreData<T extends Record<string, unknown>>(data: T) {
  return Object.fromEntries(Object.entries(data).filter(([, value]) => value !== undefined))
}
function requestCalendarSave() {
  if (!calendarReady.value || !calendarId.value || applyingRemoteData) return
  if (calendarSaveTimer) clearTimeout(calendarSaveTimer)
  calendarSaveTimer = setTimeout(() => {
    calendarSaveTimer = undefined
    void saveCalendar()
  }, 350)
}
async function saveCalendar() {
  if (calendarSaveInFlight) { calendarSaveQueued = true; return }
  if (guestMode.value) { saveGuestCalendar(); return }
  const target = calendarDoc()
  if (!target) return
  calendarSaveInFlight = true
  calendarSaveWarningTimer = setTimeout(() => {
    showSaveFailure({ code: 'deadline-exceeded' })
  }, 12000)
  try {
    await setDoc(target, {
      events: events.value.map(event => firestoreData(event)),
      wishes: wishes.value.map(wish => firestoreData(wish)),
      stickers: stickers.value.map(sticker => firestoreData(sticker)),
      updatedAt: serverTimestamp(),
    }, { merge: true })
  } catch (error) {
    console.error('[UsDay] Unable to save calendar:', error)
    pairingError.value = '行程暫時無法儲存，請稍後再試。'
    showSaveFailure(error)
  } finally {
    if (calendarSaveWarningTimer) clearTimeout(calendarSaveWarningTimer)
    calendarSaveWarningTimer = undefined
    calendarSaveInFlight = false
    if (calendarSaveQueued) {
      calendarSaveQueued = false
      requestCalendarSave()
    }
  }
}
function showSaveFailure(error: any) {
  const code = error?.code
  saveFailureMessage.value = code === 'resource-exhausted'
    ? 'Firestore 今日同步額度已滿，這次變更尚未同步。請在額度重置後重新儲存。'
    : code === 'permission-denied'
      ? '沒有儲存權限。請確認 Firestore Rules 已發布，且目前登入帳號是這個共享日曆的成員。'
      : code === 'unauthenticated'
        ? '登入狀態已失效，請重新登入後再儲存。'
        : code === 'unavailable'
          ? '目前無法連上 Firestore，可能是網路或 Firebase 服務暫時無法使用，請稍後再試。'
          : code === 'deadline-exceeded'
            ? '同步尚未完成，可能是網路或 Firebase 目前延遲。請稍後確認行程是否已出現；若沒有，請再儲存一次。'
            : `儲存失敗（${code ?? '未知錯誤'}）。請查看瀏覽器主控台的 Firebase 錯誤訊息。`
}
async function signInWithGoogle() {
  authError.value = ''; authSubmitting.value = true
  try {
    const result = await googleLogin()
    console.info('[UsDay] Google sign-in request completed:', result ? 'popup succeeded' : 'redirect started')
  }
  catch (error: any) {
    const code = error?.code as string
    console.error('[UsDay] Google sign-in failed:', error)
    authError.value = code === 'auth/unauthorized-domain'
      ? '此網站網域尚未加入 Firebase 的 Authorized domains。'
      : code === 'auth/popup-blocked'
        ? '瀏覽器封鎖了登入視窗，請允許此網站開啟彈出式視窗後再試。'
        : `Google 登入失敗（${code || '未知錯誤'}）：${error?.message || '請確認 Firebase 已啟用 Google 登入。'}`
  } finally { authSubmitting.value = false }
}
function saveGuestCalendar() {
  localStorage.setItem(guestStorageKey, JSON.stringify({
    events: events.value,
    wishes: wishes.value,
    stickers: stickers.value,
    profile: { mineName: profile.mineName, birthday: profile.birthday, mineColor: profile.mineColor, togetherColor: profile.togetherColor, anniversaryColor: profile.anniversaryColor },
  }))
}
function startGuestMode() {
  let stored: { events?: CoupleEvent[]; wishes?: CoupleWish[]; stickers?: CalendarSticker[]; profile?: Partial<CoupleProfile> } | null = null
  try { stored = JSON.parse(localStorage.getItem(guestStorageKey) ?? 'null') }
  catch { localStorage.removeItem(guestStorageKey) }
  const guestProfile = { mineName: '訪客', birthday: '2000-01-01', mineColor: '#60a5fa', togetherColor: '#fdba74', anniversaryColor: '#737373', ...stored?.profile }
  guestMode.value = true
  Object.assign(profile, defaultProfile(), guestProfile)
  events.value = Array.isArray(stored?.events) ? stored.events : []
  wishes.value = Array.isArray(stored?.wishes) ? stored.wishes : []
  stickers.value = Array.isArray(stored?.stickers) ? stored.stickers : []
  members.value = { 'local-guest': { name: profile.mineName, birthday: profile.birthday, color: profile.mineColor } }
  savedProfile.value = { mineName: profile.mineName, birthday: profile.birthday, mineColor: profile.mineColor, anniversaryColor: profile.anniversaryColor, togetherColor: profile.togetherColor }
  calendarId.value = 'local-guest-calendar'
  pairingReady.value = true
  calendarReady.value = true
  profileConfigured.value = true
  profileOpen.value = false
}
function exitGuestMode() {
  guestMode.value = false
  events.value = []
  wishes.value = []
  stickers.value = []
  selectedStickerId.value = ''
  members.value = {}
  calendarId.value = ''
  calendarReady.value = false
  pairingReady.value = false
  Object.assign(profile, defaultProfile())
}
async function logout() {
  logoutConfirm.value = false
  if (guestMode.value) { exitGuestMode(); return }
  await firebaseLogout()
}

function randomInviteCode() {
  const letters = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
  return Array.from({ length: 6 }, () => letters[Math.floor(Math.random() * letters.length)]).join('')
}
async function createCalendar() {
  if (!user.value) return
  pairingError.value = ''
  const id = crypto.randomUUID()
  const code = randomInviteCode()
  const own = { name: profile.mineName, birthday: profile.birthday, color: profile.mineColor, anniversaryColor: profile.anniversaryColor }
  const birthday = birthdayEvent()
  try {
    await setDoc(doc(db, 'coupleCalendars', id), { memberIds: [user.value.uid], members: { [user.value.uid]: own }, togetherColor: profile.togetherColor, anniversaryColor: profile.anniversaryColor, inviteCode: code, events: birthday ? [birthday] : [], wishes: [], createdAt: serverTimestamp(), updatedAt: serverTimestamp() })
    await setDoc(doc(db, 'coupleInvites', code), { calendarId: id, ownerId: user.value.uid, createdAt: serverTimestamp() })
    await setDoc(doc(db, 'coupleProfiles', user.value.uid), { calendarId: id, profile: own, updatedAt: serverTimestamp() }, { merge: true })
    createdInviteCode.value = code
    activeInviteCode.value = code
  } catch (error) {
    pairingError.value = '無法建立共享日曆，請確認 Firestore Rules 已更新並發布。'
    showSaveFailure(error)
  }
}
async function joinCalendar() {
  if (!user.value || !joinCode.value) return
  pairingError.value = ''
  const code = joinCode.value.replace(/\s/g, '').toUpperCase()
  try {
    const invite = await getDoc(doc(db, 'coupleInvites', code))
    const targetId = invite.data()?.calendarId as string | undefined
    if (!targetId) { pairingError.value = '找不到此邀請碼，請再確認一次。'; return }
    const own = { name: profile.mineName, birthday: profile.birthday, color: profile.mineColor, anniversaryColor: profile.anniversaryColor }
    const birthday = birthdayEvent()
    const calendarUpdate: Record<string, unknown> = { memberIds: arrayUnion(user.value.uid), members: { [user.value.uid]: own }, updatedAt: serverTimestamp() }
    if (birthday) calendarUpdate.events = arrayUnion(birthday)
    await setDoc(doc(db, 'coupleCalendars', targetId), calendarUpdate, { merge: true })
    await setDoc(doc(db, 'coupleProfiles', user.value.uid), { calendarId: targetId, profile: own, updatedAt: serverTimestamp() }, { merge: true })
  } catch (error) {
    pairingError.value = '加入失敗，請確認邀請碼與 Firestore Rules。'
    showSaveFailure(error)
  }
}
async function copyInviteCode() {
  try { await navigator.clipboard.writeText(createdInviteCode.value) }
  catch { pairingError.value = '無法自動複製，請手動複製邀請碼。' }
}
async function openInvite() {
  if (!user.value || !calendarId.value) return
  pairingError.value = ''
  try {
    if (!activeInviteCode.value) {
      const code = randomInviteCode()
      await setDoc(doc(db, 'coupleInvites', code), { calendarId: calendarId.value, ownerId: user.value.uid, createdAt: serverTimestamp() })
      await setDoc(doc(db, 'coupleCalendars', calendarId.value), { inviteCode: code, updatedAt: serverTimestamp() }, { merge: true })
      activeInviteCode.value = code
    }
    inviteOpen.value = true
  } catch (error) {
    pairingError.value = '無法建立邀請碼，請確認 Firestore Rules 已發布。'
    showSaveFailure(error)
  }
}
function startCalendarSync(id: string) {
  if (activeCalendarId === id) return
  stopCalendarSync?.(); activeCalendarId = id; calendarReady.value = false
  stopCalendarSync = onSnapshot(doc(db, 'coupleCalendars', id), snapshot => {
    applyingRemoteData = true
    const data = snapshot.data() as { events?: CoupleEvent[]; wishes?: CoupleWish[]; stickers?: CalendarSticker[]; members?: Record<string, CalendarMember>; inviteCode?: string; togetherColor?: string; anniversaryColor?: string } | undefined
    events.value = data?.events ?? []
    wishes.value = data?.wishes ?? []
    stickers.value = data?.stickers ?? []
    members.value = data?.members ?? {}
    activeInviteCode.value = data?.inviteCode ?? ''
    const togetherColorDirty = profile.togetherColor !== savedProfile.value.togetherColor
    const anniversaryColorDirty = profile.anniversaryColor !== savedProfile.value.anniversaryColor
    if (data?.togetherColor) {
      savedProfile.value.togetherColor = data.togetherColor
      if (!togetherColorDirty) profile.togetherColor = data.togetherColor
    }
    if (data?.anniversaryColor) {
      savedProfile.value.anniversaryColor = data.anniversaryColor
      if (!anniversaryColorDirty) profile.anniversaryColor = data.anniversaryColor
    }
    const birthdayChanged = syncBirthdayEvent()
    calendarReady.value = true
    nextTick(() => { applyingRemoteData = false; if (birthdayChanged) requestCalendarSave() })
  }, error => {
    console.error('[UsDay] Unable to read calendar:', error)
    pairingError.value = '讀取共享日曆失敗，請確認 Firestore Rules 已發布。'
    showSaveFailure(error)
  })
}

onMounted(() => {
  window.addEventListener('pointermove', moveSticker)
  window.addEventListener('pointerup', stopStickerDrag)
  window.addEventListener('pointercancel', stopStickerDrag)
  window.addEventListener('scroll', handleStickerScroll, { passive: true })
  stopAuthListener = onAuthStateChanged(auth, currentUser => {
    console.info('[UsDay] Firebase auth state:', currentUser?.isAnonymous ? 'anonymous' : currentUser?.uid ?? 'signed out')
    const signedInUser = currentUser?.isAnonymous ? null : currentUser
    stopCalendarSync?.(); stopProfileSync?.(); activeCalendarId = ''; calendarReady.value = false; calendarId.value = ''; pairingReady.value = false; events.value = []; wishes.value = []; stickers.value = []; selectedStickerId.value = ''; user.value = signedInUser; authReady.value = true
    Object.assign(profile, defaultProfile())
    if (!signedInUser) return
    stopProfileSync = onSnapshot(doc(db, 'coupleProfiles', signedInUser.uid), snapshot => {
      applyingRemoteData = true
      const data = snapshot.data() as { profile?: { name?: string; birthday?: string; color?: string; anniversaryColor?: string }; calendarId?: string } | undefined
      const saved = savedProfile.value
      const local = { ...profile }
      const remote = data?.profile
      const mineNameDirty = local.mineName !== saved.mineName
      const birthdayDirty = local.birthday !== saved.birthday
      const mineColorDirty = local.mineColor !== saved.mineColor
      Object.assign(profile, defaultProfile(), {
        togetherColor: local.togetherColor,
        anniversaryColor: local.anniversaryColor,
        mineName: mineNameDirty ? local.mineName : remote?.name ?? '',
        birthday: birthdayDirty ? local.birthday : remote?.birthday ?? '',
        mineColor: mineColorDirty ? local.mineColor : remote?.color ?? defaultProfile().mineColor,
      })
      savedProfile.value = { mineName: remote?.name ?? '', birthday: remote?.birthday ?? '', mineColor: remote?.color ?? defaultProfile().mineColor, anniversaryColor: saved.anniversaryColor, togetherColor: saved.togetherColor }
      profileConfigured.value = Boolean(data?.profile?.name?.trim() && data?.profile?.birthday)
      profileOpen.value = !profileConfigured.value
      calendarId.value = data?.calendarId ?? ''
      pairingReady.value = true
      if (calendarId.value) startCalendarSync(calendarId.value)
      nextTick(() => { applyingRemoteData = false })
    })
  })
})
onUnmounted(() => {
  if (calendarSaveTimer) clearTimeout(calendarSaveTimer)
  if (calendarSaveWarningTimer) clearTimeout(calendarSaveWarningTimer)
  if (stickerScrollTimer) clearTimeout(stickerScrollTimer)
  document.body.style.overflow = previousBodyOverflow
  unlockSettingsScroll()
  clearStickerDraft()
  window.removeEventListener('pointermove', moveSticker)
  window.removeEventListener('pointerup', stopStickerDrag)
  window.removeEventListener('pointercancel', stopStickerDrag)
  window.removeEventListener('scroll', handleStickerScroll)
  stopCalendarSync?.(); stopProfileSync?.(); stopAuthListener?.()
})
</script>

<style scoped lang="scss">
$ink: #171717;
$muted: #737373;
$line: #e5e5e5;
$surface: #fff;

.calendar-loading {
  display:grid;
  min-height:100vh;
  place-content:center;
  justify-items:center;
  gap:10px;
  overflow:hidden;
  background:radial-gradient(circle at 50% 42%,#ffedd5,transparent 14rem),#fffbf5;
  color:#4a2d1b;
  font-family:ui-rounded,"SF Pro Rounded","Noto Sans TC",sans-serif;
  text-align:center
}
.loading-heart {
  position:relative;
  display:grid;
  width:92px;
  height:92px;
  margin-bottom:4px;
  place-items:center
}
.loading-heart img {
  position:relative;
  z-index:1;
  width:26px;
  height:26px;
  border-radius:8px;
  box-shadow:0 10px 22px #8b5cf640;
  animation:icon-float 1.7s ease-in-out infinite
}
.loading-ring {
  position:absolute;
  inset:16px;
  border:2px solid #ddd6fe;
  border-top-color:#8b5cf6;
  border-radius:50%;
  animation:loading-spin 1.3s linear infinite
}
.calendar-loading h1 {
  margin:0;
  font-size:28px;
  letter-spacing:-.05em
}
.calendar-loading p {
  margin:0;
  color:#737373;
  font-size:13px;
  font-weight:700
}
.calendar-loading--dark {
  background:radial-gradient(circle at 50% 42%,#4c2f47,transparent 14rem),#171217;
  color:#f5edf1
}
.calendar-loading--dark p { color:#b9a8b0 }
.calendar-loading--dark .loading-ring { border-color:#5d4e58; border-top-color:#f5edf1 }
@keyframes loading-spin { to { transform:rotate(360deg) } }
@keyframes icon-float {
  0%,100% { transform:translateY(0) scale(1) }
  50% { transform:translateY(-5px) scale(1.05) }
}
@media (prefers-reduced-motion: reduce) {
  .loading-heart img,.loading-ring { animation:none }
}
.calendar-page-enter-active {
  transition:opacity .35s ease-out,transform .35s ease-out
}
.calendar-page-leave-active {
  transition:opacity .16s ease-in
}
.calendar-page-enter-from,.calendar-page-leave-to {
  opacity:0;
  transform:translateY(8px)
}

.auth-page {
  @apply grid min-h-screen place-items-center;
  padding:24px;
  background:radial-gradient(circle at 50% 12%,#ffedd5,transparent 22rem),#fffaf5;
}
.auth-card {
  width:min(100%,400px);
  padding:30px;
  border:1px solid #fed7aa;
  border-radius:24px;
  background:#fff;
  box-shadow:0 16px 40px #9a5a1a18
}
.auth-card h1 {
  margin:0;
  font-size:30px;
  letter-spacing:-.05em
}
.auth-card>p:not(.eyebrow):not(.auth-error) {
  margin:10px 0 18px;
  color:#737373;
  font-size:14px;
  line-height:1.6
}
.auth-heart {
  width:42px;
  height:42px;
  margin-bottom:18px;
  border-radius:14px;
  box-shadow:0 6px 16px #8b5cf630
}
.auth-perks {
  display:grid;
  gap:7px;
  margin:0 0 22px;
  color:#9a5a1a;
  font-size:12px;
  font-weight:700
}
.google-login {
  display:flex;
  align-items:center;
  justify-content:center;
  width:100%;
  gap:11px;
  padding:12px;
  border:1px solid #d4d4d4;
  border-radius:12px;
  background:#fff;
  color:#262626;
  cursor:pointer;
  font-size:15px;
  font-weight:800
}
.google-login:disabled {
  opacity:.6
}
.google-login span {
  display:grid;
  width:22px;
  height:22px;
  border-radius:50%;
  place-items:center;
  background:#fff;
  color:#4285f4;
  font-weight:900
}
.auth-divider {
  display:flex;
  align-items:center;
  gap:10px;
  margin:18px 0;
  color:#a3a3a3;
  font-size:12px
}
.auth-divider::before,.auth-divider::after {
  height:1px;
  flex:1;
  background:#e5e5e5;
  content:""
}
.guest-login {
  width:100%;
  padding:12px;
  border:1px solid #fdba74;
  border-radius:12px;
  background:#fff7ed;
  color:#c2410c;
  cursor:pointer;
  font:inherit;
  font-size:14px;
  font-weight:800
}
.guest-login:hover { background:#ffedd5 }
.guest-note {
  margin:10px 0 0!important;
  color:#a3a3a3!important;
  font-size:11px!important;
  text-align:center
}
.auth-error {
  margin:0 0 12px!important;
  color:#b91c1c!important;
  font-size:12px!important
}
.auth-page--dark {
  background:radial-gradient(circle at 50% 12%,#4c2f47,transparent 22rem),#171217;
  color:#f5edf1
}
.auth-page--dark .auth-card {
  border-color:#543e4c;
  background:#241d22;
  box-shadow:0 16px 40px #00000050
}
.auth-page--dark .auth-card>p:not(.eyebrow):not(.auth-error),
.auth-page--dark .guest-note,
.auth-page--dark .auth-divider { color:#b9a8b0!important }
.auth-page--dark .auth-perks { color:#e8b6ca }
.auth-page--dark .google-login {
  border-color:#5d4e58;
  background:#30262d;
  color:#f5edf1
}
.auth-page--dark .google-login span { background:#f5edf1 }
.auth-page--dark .auth-divider::before,.auth-page--dark .auth-divider::after { background:#493b44 }
.auth-page--dark .guest-login {
  border-color:#a35675;
  background:#382630;
  color:#f6c1d5
}
.auth-page--dark .guest-login:hover { background:#49313e }
.calendar-app {
  min-height:100vh;
  padding:24px max(12px,calc((100% - 680px)/2));
  overflow-x:clip;
  background:radial-gradient(circle at top right,#ffe3ee,transparent 31rem),#fff9fa;
  color:#3f2731;
  font-family:ui-rounded,"SF Pro Rounded","Noto Sans TC",sans-serif
}
.topbar,.month-heading,.section-heading,.composer-heading {
  @apply flex items-center justify-between;
}
.topbar {
  margin-bottom:24px
}
.back,.add-button,.small-add,.month-heading button,.composer-heading button {
  border:0;
  cursor:pointer
}
.back {
  width:40px;
  height:40px;
  border-radius:50%;
  background:#fff;
  color:#9f526c;
  font-size:22px;
  line-height:40px;
  text-align:center;
  text-decoration:none
}
.topbar>div {
  flex:1;
  margin-left:14px
}
.topbar>.brand {
  display:flex;
  align-items:center;
  gap:10px;
}
.topbar>.brand img {
  width:38px;
  height:38px;
  flex:none;
  border-radius:11px;
  box-shadow:0 4px 12px #00000014
}
.topbar>.brand h1 { margin:0 }
.eyebrow {
  margin:0 0 5px;
  color:#c47790;
  font-size:10px;
  font-weight:800;
  letter-spacing:.14em
}
.topbar h1,.hero-card h2,.calendar-card h2,.agenda h2,.composer h2 {
  margin:0;
  letter-spacing:-.04em
}
.topbar h1 {
  font-size:24px
}
.topbar h1 span {
  color:#ec4899
}
.add-button {
  border-radius:15px;
  background:#ec4899;
  color:#fff;
  font-weight:800;
  padding:12px 15px
}
.hero-card {
  margin-bottom:18px;
  padding:25px;
  border-radius:28px;
  background:linear-gradient(135deg,#ee5a95,#f58bb5);
  box-shadow:0 14px 32px #ec489950;
  color:#fff
}
.hero-card .eyebrow {
  color:#ffe1ec
}
.hero-card h2 {
  font-size:25px
}
.countdown {
  margin:8px 0 20px;
  font-size:18px;
  font-weight:700
}
.empty-copy {
  margin:8px 0 20px;
  line-height:1.6
}
.text-button {
  border:0;
  border-radius:12px;
  background:#ffffff29;
  color:#fff;
  cursor:pointer;
  font-weight:800;
  padding:9px 12px
}
.calendar-card,.agenda {
  margin-bottom:18px;
  padding:20px;
  border:1px solid #f8e8ed;
  border-radius:25px;
  background:#fff;
  box-shadow:0 10px 28px #7b3b5010
}
.month-heading h2,.agenda h2 {
  font-size:18px
}
.month-heading button {
  width:34px;
  height:34px;
  border-radius:50%;
  background:#fff3f7;
  color:#ce547d;
  font-size:26px;
  line-height:28px
}
.weekdays,.days-grid {
  display:grid;
  grid-template-columns:repeat(7,1fr)
}
.weekdays {
  margin:19px 0 7px;
  color:#bc8798;
  font-size:11px;
  text-align:center
}
.day-cell {
  position:relative;
  height:53px;
  padding:5px 1px;
  border:0;
  border-radius:13px;
  background:none;
  color:#4b3540;
  cursor:pointer
}
.day-cell.selected {
  background:#fff0f5;
  color:#d83770
}
.day-cell.today .date-number {
  display:inline-grid;
  width:24px;
  height:24px;
  border-radius:50%;
  place-items:center;
  background:#ec4899;
  color:#fff
}
.day-cell.muted {
  color:#d9c7ce
}
.day-cell.holiday:not(.today) {
  color:#d84271
}
.date-number {
  font-size:13px;
  font-weight:700
}
.holiday-name {
  margin-left:2px;
  color:#df3d70;
  font-size:8px;
  font-weight:900
}
.dots {
  position:absolute;
  right:0;
  bottom:6px;
  left:0;
  display:flex;
  justify-content:center;
  gap:3px
}
.dots i {
  width:4px;
  height:4px;
  border-radius:50%
}
.dots .together,.event-row.together .event-mark {
  background:#ec4899
}
.dots .mine,.event-row.mine .event-mark {
  background:#7c77d6
}
.dots .partner,.event-row.partner .event-mark {
  background:#4fb59f
}
.dots .anniversary,.event-row.anniversary .event-mark {
  background:#f4ad3d
}
.dots .vacation,.event-row.vacation .event-mark {
  background:#31a8a1
}
.dots .work,.event-row.work .event-mark {
  background:#52667c
}
.section-heading {
  margin-bottom:14px
}
.small-add {
  width:34px;
  height:34px;
  border-radius:50%;
  background:#fff0f5;
  color:#df3c77;
  font-size:23px
}
.holiday-banner {
  margin:-3px 0 12px;
  padding:10px 12px;
  border:1px solid #ffd7e3;
  border-radius:13px;
  background:#fff3f6;
  color:#c34d72;
  font-size:12px;
  font-weight:700
}
.event-list {
  display:grid;
  gap:10px
}
.event-row {
  display:flex;
  align-items:center;
  padding:12px;
  border-radius:16px;
  background:#fffbfc
}
.event-row--editable { cursor:pointer }
.event-mark {
  width:5px;
  height:34px;
  margin-right:11px;
  border-radius:8px
}
.event-detail {
  flex:1
}
.event-detail p {
  margin:0 0 4px;
  font-size:14px;
  font-weight:800
}
.event-detail span {
  color:#9c7884;
  font-size:12px
}
.delete {
  border:0;
  background:transparent;
  color:#c7a9b2;
  cursor:pointer;
  font-size:22px
}
.empty-day {
  width:100%;
  padding:18px;
  border:1px dashed #efbed0;
  border-radius:15px;
  background:#fff7fa;
  color:#bd6a86;
  cursor:pointer
}
.local-note {
  width:90%;
  margin:0 auto;
  color:#a68b95;
  font-size:11px;
  line-height:1.6;
  text-align:center
}
.modal-backdrop {
  position:fixed;
  z-index:10;
  inset:0;
  display:flex;
  align-items:end;
  justify-content:center;
  background:#31132166;
  animation:modal-fade-in .18s ease-out both
}
.composer {
  box-sizing:border-box;
  width:100%;
  max-width:680px;
  max-height:calc(100dvh - 24px);
  padding:25px 24px 34px;
  border-radius:28px 28px 0 0;
  background:#fff;
  overflow-y:auto;
  overscroll-behavior:contain;
  animation:modal-sheet-in .22s cubic-bezier(.22,.8,.28,1) both
}
.composer-heading {
  margin-bottom:22px
}
.composer-heading button {
  width:34px;
  height:34px;
  border-radius:50%;
  background:#fff0f5;
  color:#bd617d;
  font-size:23px
}
.composer label {
  display:grid;
  gap:7px;
  margin:0 0 15px;
  color:#755562;
  font-size:12px;
  font-weight:800
}
.composer input,.composer select,.date-control {
  box-sizing:border-box;
  width:100%;
  min-width:0;
  padding:12px;
  border:1px solid #f2dce4;
  border-radius:11px;
  background:#fff8fa;
  color:#4d3340;
  font:inherit;
  font-size:15px
}
.field-row {
  display:grid;
  grid-template-columns:minmax(0,1fr) minmax(0,1fr);
  gap:12px
}
.field-row>* { min-width:0 }
.date-control {
  position:relative;
  display:flex;
  min-width:0;
  min-height:44px;
  align-items:center;
  padding:12px 10px;
  border:1px solid #f2dce4;
  border-radius:11px;
  background:#fff8fa;
  color:#4d3340;
  font-size:14px;
  letter-spacing:-.03em;
  line-height:1;
  white-space:nowrap
}
.date-control>input[type=date] {
  position:absolute;
  inset:0;
  width:100%;
  height:100%;
  min-width:0;
  padding:0;
  border:0;
  opacity:.01;
  cursor:pointer
}
.time-picker {
  display:grid;
  grid-template-columns:minmax(0,1fr) auto minmax(0,1fr);
  align-items:center;
  gap:5px
}
.time-picker span { font-size:16px; line-height:1 }
.time-picker select { min-width:0 }
.field-row.is-disabled {
  opacity:.45
}
.field-row.is-disabled input {
  cursor:not-allowed
}
.composer .check {
  display:flex;
  align-items:center;
  gap:8px
}
.composer .check input {
  width:auto;
  accent-color:#ec4899
}
.save {
  width:100%;
  padding:14px;
  border:0;
  border-radius:14px;
  background:#ec4899;
  color:#fff;
  cursor:pointer;
  font-size:15px;
  font-weight:800
}
.save:disabled {
  cursor:not-allowed;
  opacity:.45
}
@media(min-width:640px) {
  .calendar-app {
    padding-top:42px
  }
  .topbar {
    margin-bottom:30px
  }
  .calendar-card,.agenda {
    padding:25px
  }
  .day-cell {
    height:65px
  }
  .modal-backdrop {
    align-items:center;
    padding:25px
  }
  .composer {
    border-radius:28px
  }
}
.calendar-app {
  background:radial-gradient(circle at top right,#e5e5e5,transparent 31rem),#fafafa;
  color:#171717
}
.calendar-app button:not(:disabled) {
  transition:transform .16s ease, background-color .16s ease, color .16s ease, box-shadow .16s ease, opacity .16s ease;
}
.calendar-app button:not(:disabled):active {
  transform:scale(.96);
}
.back,.calendar-card,.agenda,.composer {
  background:#fff
}
.back {
  color:#404040;
  box-shadow:0 4px 16px #00000012
}
.top-actions {
  display:flex;
  flex:none!important;
  gap:8px;
  margin-left:10px!important
}
.settings-button {
  width:40px;
  height:40px;
  border:0;
  border-radius:13px;
  background:#f5f5f5;
  color:#404040;
  cursor:pointer;
  font-size:17px
}
.eyebrow {
  color:#737373
}
.topbar h1 span {
  color:#171717
}
.add-button,.save {
  background:#171717
}
.hero-card {
  background:linear-gradient(135deg,#171717,#525252);
  box-shadow:0 14px 32px #00000030
}
.hero-card .eyebrow {
  color:#d4d4d4
}
.text-button {
  background:#ffffff20
}
.calendar-card,.agenda {
  border-color:#e5e5e5;
  box-shadow:0 10px 28px #0000000c
}
.month-heading button,.small-add,.composer-heading button {
  background:#f5f5f5;
  color:#404040
}
.weekdays {
  color:#737373
}
.weekdays span:first-child,.weekdays span:last-child {
  color:#dc2626
}
.day-cell {
  height:78px;
  color:#262626;
}
.day-cell.selected {
  background:#e5e5e5;
  color:#171717
}
.day-cell.today .date-number {
  width:24px;
  margin-inline:auto;
  background:#171717
}
.day-cell.muted {
  color:#d4d4d4
}
.day-cell.holiday:not(.today) {
  color:#171717
}
.day-cell.holiday:not(.today):not(.muted) {
  color:#be123c
}
.date-number {
  position:absolute;
  top:6px;
  right:0;
  left:0;
  display:grid;
  height:24px;
  align-items:center;
  justify-content:center;
  z-index:1
}
.holiday-name {
  position:absolute;
  top:34px;
  right:0;
  left:0;
  overflow:hidden;
  margin:0 auto;
  color:#dc2626;
  font-size:7px;
  font-weight:700;
  letter-spacing:-.04em;
  line-height:1;
  max-width:38px;
  text-overflow:ellipsis;
  white-space:nowrap
}
.day-cell.holiday:not(.muted) .holiday-name {
  color:#dc2626
}
.day-cell.muted,
.day-cell.muted.holiday:not(.today) {
  color:#d4d4d4;

  .holiday-name {
    color:#d4d4d4;
  }
}
.event-bars {
  position:absolute;
  /* Leave room for two full event lanes inside the mobile day cell.
     Previously the second lane extended past the cell and was rounded by
     the cell's overflow clipping. */
  top:46px;
  right:0;
  left:0;
  display:grid;
  grid-auto-rows:14px;
  row-gap:2px;
  column-gap:0;
  height:30px;
  overflow:hidden
}
.event-bars--scrollable {
  overflow-x:hidden;
  overflow-y:auto;
  overscroll-behavior:contain;
  scrollbar-width:thin;
  touch-action:pan-y;
  -webkit-overflow-scrolling:touch
}
.event-bars i {
  display:block;
  grid-row:var(--event-row);
  min-width:0;
  width:calc(100% + var(--event-left-bleed) + var(--event-right-bleed));
  box-sizing:border-box;
  overflow:hidden;
  border-radius:var(--event-start-radius) var(--event-end-radius) var(--event-end-radius) var(--event-start-radius);
  color:#1f2937;
  font-size:9px;
  font-style:normal;
  font-weight:700;
  line-height:14px;
  padding:0 3px;
  text-align:left;
  text-overflow:ellipsis;
  transform:translateX(var(--event-offset));
  white-space:nowrap
}
.event-bars .mine {
  background:#bfdbfe;
  color:#1e3a8a
}
.event-bars .partner {
  background:#ddd6fe;
  color:#5b21b6
}
.event-bars .together {
  background:#fed7aa;
  color:#9a3412
}
.event-bars .anniversary {
  background:#d4d4d4;
  color:#262626
}
.event-bars .vacation {
  background:#bfdbfe;
  color:#1e3a8a
}
.event-bars .work {
  background:#ddd6fe;
  color:#5b21b6
}
.event-more {
  position:absolute;
  top:31px;
  right:0;
  z-index:2;
  min-width:13px;
  padding:0 2px;
  border:1px solid #d4d4d4;
  border-radius:999px;
  background:#fff;
  color:#737373;
  font-size:8px;
  font-weight:800;
  line-height:12px;
  text-align:center
}
.day-stickers {
  position:absolute;
  z-index:4;
  inset:27px 0 2px;
  pointer-events:none
}
.calendar-sticker {
  position:absolute;
  display:grid;
  width:24px;
  height:24px;
  place-items:center;
  cursor:grab;
  pointer-events:auto;
  touch-action:none;
  transform:translate(-50%,-50%) scale(var(--sticker-scale));
  transition:filter .15s ease
}
.calendar-sticker:active { cursor:grabbing }
.calendar-sticker.selected { filter:drop-shadow(0 0 0 #fff) drop-shadow(0 0 2px #171717) }
.calendar-sticker.stickers-hidden {
  visibility:hidden;
  opacity:0
}
.calendar-sticker img {
  display:block;
  max-width:100%;
  max-height:100%;
  object-fit:contain;
  pointer-events:none
}
.calendar-sticker.stickers-revealing img {
  animation:sticker-drop .34s cubic-bezier(.22,.9,.3,1.2) var(--sticker-delay) both
}
@keyframes sticker-drop {
  0% { opacity:0; transform:translateY(-18px) scale(.72) }
  72% { opacity:1; transform:translateY(2px) scale(1.05) }
  100% { opacity:1; transform:translateY(0) scale(1) }
}
.agenda-actions {
  display:flex;
  align-items:center;
  gap:8px
}
.small-sticker,.small-remove-sticker {
  border:1px solid #d4d4d4;
  border-radius:10px;
  background:#fff;
  color:#404040;
  cursor:pointer;
  font:inherit;
  font-size:12px;
  font-weight:800;
  padding:8px 10px
}
.small-sticker:disabled {
  cursor:not-allowed;
  opacity:.42
}
.small-remove-sticker {
  border-color:#fecaca;
  background:#fff7f7;
  color:#b91c1c
}
.dots .together,.event-row.together .event-mark {
  background:#fb923c
}
.dots .mine,.event-row.mine .event-mark {
  background:#3b82f6
}
.dots .partner,.event-row.partner .event-mark {
  background:#8b5cf6
}
.dots .anniversary,.event-row.anniversary .event-mark {
  background:#525252
}
.dots .vacation,.event-row.vacation .event-mark {
  background:#3b82f6
}
.dots .work,.event-row.work .event-mark {
  background:#8b5cf6
}
.event-row .event-mark {
  background:var(--event-color)!important
}
.holiday-banner {
  border-color:#d4d4d4;
  background:#f5f5f5;
  color:#404040
}
.event-row {
  background:#fafafa
}
.event-detail span,.local-note {
  color:#737373
}
.empty-day {
  border-color:#a3a3a3;
  background:#fafafa;
  color:#525252
}
.composer input,.composer select,.date-control {
  border-color:#d4d4d4;
  background:#fafafa;
  color:#262626
}
.composer label {
  color:#525252
}
.sticker-composer .sticker-upload-control {
  display:grid;
  gap:7px;
  margin:0 0 6px;
  color:#525252;
  font-size:12px;
  font-weight:800
}
.sticker-composer input[type=file] {
  box-sizing:border-box;
  width:100%;
  padding:10px;
  border:1px dashed #a3a3a3;
  border-radius:11px;
  background:#fafafa;
  color:#525252;
  font:inherit
}
.sticker-upload-note {
  margin:0 0 16px;
  color:#737373;
  font-size:11px
}
.sticker-preview {
  display:grid;
  min-height:150px;
  margin:0 0 18px;
  padding:14px;
  place-items:center;
  border:1px dashed #d4d4d4;
  border-radius:16px;
  background:linear-gradient(45deg,#fafafa 25%,transparent 25%) 0 0/16px 16px,linear-gradient(-45deg,#fafafa 25%,transparent 25%) 0 0/16px 16px,#fff
}
.sticker-preview img {
  max-width:100%;
  max-height:220px;
  object-fit:contain
}
.sticker-processing {
  display:flex;
  align-items:center;
  gap:12px;
  margin:0 0 18px;
  padding:13px;
  border:1px solid #d4d4d4;
  border-radius:14px;
  background:#fafafa;
  color:#404040
}
.sticker-processing strong {
  display:block;
  font-size:13px
}
.sticker-processing p {
  margin:3px 0 0;
  color:#737373;
  font-size:11px;
  line-height:1.45
}
.sticker-spinner {
  width:22px;
  height:22px;
  flex:none;
  border:3px solid #d4d4d4;
  border-top-color:#171717;
  border-radius:50%;
  animation:sticker-spin .8s linear infinite
}
@keyframes sticker-spin { to { transform:rotate(360deg) } }
.profile-copy {
  margin:0 0 20px;
  color:#737373;
  font-size:13px
}
.profile-save-error {
  margin:-8px 0 16px;
  padding:10px 12px;
  border:1px solid #fecaca;
  border-radius:10px;
  background:#fff1f2;
  color:#be123c;
  font-size:12px;
  font-weight:700;
  line-height:1.5
}
.profile-row {
  display:grid;
  grid-template-columns:minmax(0,.75fr) minmax(0,1.25fr) 48px;
  gap:12px
}
.profile-row label {
  min-width:0;
}
.profile-row input {
  min-width:0;
}
.profile-row label:last-child input {
  justify-self:end;
}
.profile-form input[type=color] {
  height:44px;
  padding:4px
}
.composer .check input {
  accent-color:#171717
}
@media(min-width:640px) {
  .day-cell {
    height:90px
  }
  .calendar-sticker {
    width:27px;
    height:27px
  }
  .event-bars i {
    font-size:10px;
    line-height:16px
  }
  .event-bars {
    grid-auto-rows:16px;
    height:34px
  }
}
.invite-from-settings,.logout-from-settings {
  width:100%;
  margin:2px 0 14px;
  padding:12px;
  border:1px solid #171717;
  border-radius:12px;
  background:#fff;
  color:#171717;
  cursor:pointer;
  font:inherit;
  font-size:14px;
  font-weight:800
}
.logout-from-settings {
  border-color:#dc2626;
  color:#b91c1c
}
.settings-page {
  padding-bottom:82px
}
.settings-card {
  box-sizing:border-box;
  padding:22px;
  border:1px solid #e5e5e5;
  border-radius:22px;
  background:#fff;
  box-shadow:0 10px 28px #0000000c
}
.settings-card h2 {
  margin:0;
  font-size:22px
}
.partner-settings {
  margin:2px 0 16px;
  padding:14px;
  border:1px solid #e5e5e5;
  border-radius:14px;
  background:#fafafa
}
.partner-settings p {
  margin:0 0 11px;
  color:#737373;
  font-size:11px;
  font-weight:800
}
.partner-settings .profile-row label {
  margin-bottom:0
}
.partner-settings input:disabled {
  cursor:not-allowed;
  opacity:.65
}
.settings-card label {
  display:grid;
  gap:7px;
  margin:0 0 15px;
  color:#525252;
  font-size:12px;
  font-weight:800
}
.settings-card input {
  box-sizing:border-box;
  width:100%;
  padding:12px;
  border:1px solid #d4d4d4;
  border-radius:11px;
  background:#fafafa;
  color:#262626;
  font:inherit;
  font-size:15px
}
.settings-card input[type=color] {
  box-sizing:border-box;
  width:40px;
  min-width:40px;
  height:40px;
  padding:3px
}
/* iOS Safari zooms focused text controls below 16px, which can expose a
   horizontal viewport scrollbar. Keep controls at the native mobile size. */
@media (max-width:639px) {
  .calendar-app input:not([type=color]),
  .calendar-app select,
  .calendar-app textarea {
    font-size:16px
  }
}
.settings-card .anniversary-color {
  display:grid;
  grid-template-columns:minmax(0,1fr) 48px;
  align-items:center;
  gap:12px;
}
.settings-card .anniversary-color input {
  justify-self:end;
}
.theme-setting {
  display:flex;
  align-items:center;
  justify-content:space-between;
  gap:12px;
  margin:2px 0 16px;
  padding:14px;
  border:1px solid #e5e5e5;
  border-radius:14px;
  background:#fafafa
}
.theme-setting strong,.theme-setting span {
  display:block
}
.theme-setting strong {
  color:#262626;
  font-size:13px
}
.theme-setting div>span {
  margin-top:3px;
  color:#737373;
  font-size:11px
}
.theme-setting button {
  display:flex;
  flex:none;
  align-items:center;
  gap:5px;
  padding:9px 11px;
  border:1px solid #d4d4d4;
  border-radius:11px;
  background:#fff;
  color:#262626;
  cursor:pointer;
  font:inherit;
  font-size:12px;
  font-weight:800
}
.theme-setting button:hover { background:#f5f5f5 }
.wishlist-page {
  padding:4px 0 88px
}
.wishlist-heading h2 {
  margin:0;
  font-size:26px;
  letter-spacing:-.04em
}
.wishlist-heading>p:last-child {
  margin:7px 0 20px;
  color:#737373;
  font-size:13px
}
.wish-create {
  display:flex;
  gap:10px;
  margin-bottom:12px
}
.wish-create-fields {
  display:grid;
  flex:1;
  gap:8px
}
.wish-create input {
  min-width:0;
  padding:13px 14px;
  border:1px solid #d4d4d4;
  border-radius:13px;
  background:#fff;
  color:#262626;
  font:inherit
}
.wish-create button,.wish-schedule {
  border:0;
  border-radius:13px;
  background:#171717;
  color:#fff;
  cursor:pointer;
  font:inherit;
  font-weight:800
}
.wish-create button { align-self:stretch; padding:0 16px }
.wish-create button:disabled { background:#d4d4d4; color:#737373; cursor:not-allowed }
.wish-categories {
  display:flex;
  gap:8px;
  margin-bottom:20px;
  overflow-x:auto;
  scrollbar-width:none
}
.wish-categories button {
  flex:none;
  padding:8px 12px;
  border:1px solid #d4d4d4;
  border-radius:999px;
  background:#fff;
  color:#525252;
  cursor:pointer;
  font:inherit;
  font-size:12px;
  font-weight:800
}
.wish-categories button.active { border-color:#171717; background:#171717; color:#fff }
.wish-list { border-top:1px solid #e5e5e5 }
.wish-row {
  display:flex;
  align-items:center;
  gap:12px;
  min-height:78px;
  border-bottom:1px solid #e5e5e5
}
.wish-check {
  display:grid;
  width:30px;
  height:30px;
  flex:none;
  border:2px solid #737373;
  border-radius:50%;
  place-items:center;
  background:#fff;
  color:#fff;
  cursor:pointer;
  font-size:17px;
  font-weight:900
}
.wish-row.completed .wish-check { border-color:#171717; background:#171717 }
.wish-detail { min-width:0; flex:1 }
.wish-detail h3 { margin:0; color:#171717; font-size:16px }
.wish-detail p { margin:4px 0 0; color:#737373; font-size:12px }
.wish-map-link { display:inline-block; margin-top:5px; color:#2563eb; font-size:12px; font-weight:800; text-decoration:none }
.wish-row.completed .wish-detail h3 { color:#a3a3a3; text-decoration:line-through }
.wish-schedule { padding:9px 11px; font-size:12px }
.wish-scheduled { flex:none; color:#737373; font-size:12px; font-weight:800 }
.wish-delete { padding:5px; border:0; background:transparent; color:#a3a3a3; cursor:pointer; font-size:18px }
.wishlist-note { margin:17px 0 0; color:#a3a3a3; font-size:11px; line-height:1.6 }
.bottom-tabs {
  position:fixed;
  z-index:5;
  right:0;
  bottom:0;
  left:0;
  display:grid;
  grid-template-columns:repeat(4,1fr);
  padding:8px max(20px,calc((100% - 680px)/2));
  border-top:1px solid $line;
  background:#ffffffed;
  backdrop-filter:blur(12px);

  button {
    @apply grid;
    gap:3px;
    border:0;
    background:transparent;
    color:$muted;
    cursor:pointer;
    font:inherit;
    font-size:11px;
    font-weight:800;
    padding:5px;

    &.active {
      border-radius:12px;
      background:$line;
      color:$ink;
    }
  }

  .tab-icon {
    display:grid;
    width:20px;
    height:20px;
    place-items:center;
    margin:auto;

    svg {
      width:19px;
      height:19px;
      fill:none;
      stroke:currentColor;
      stroke-linecap:round;
      stroke-linejoin:round;
      stroke-width:1.8;
    }
  }
}
.anniversary-page {
  padding-bottom:82px
}
.tab-switch-enter-active,
.tab-switch-leave-active {
  transition:opacity .18s ease, transform .18s ease;
}
.tab-switch-enter-from {
  opacity:0;
  transform:translateY(6px);
}
.tab-switch-leave-to {
  opacity:0;
  transform:translateY(-3px);
}
@keyframes modal-fade-in {
  from { opacity:0; }
  to { opacity:1; }
}
@keyframes modal-sheet-in {
  from { opacity:0; transform:translateY(18px) scale(.985); }
  to { opacity:1; transform:translateY(0) scale(1); }
}
@media (prefers-reduced-motion:reduce) {
  *,*::before,*::after {
    animation-duration:.01ms!important;
    transition-duration:.01ms!important;
  }
}
.confirm-modal {
  max-width:390px
}
.confirm-modal h2 {
  margin:0;
  font-size:22px
}
.confirm-actions {
  display:grid;
  grid-template-columns:1fr 1fr;
  gap:10px;
  margin-top:22px
}
.confirm-actions.three-actions {
  grid-template-columns:repeat(3,1fr);
}
.confirm-actions button {
  padding:12px;
  border:1px solid #d4d4d4;
  border-radius:12px;
  background:#fff;
  color:#404040;
  cursor:pointer;
  font:inherit;
  font-weight:800
}
.confirm-actions .confirm-logout {
  border-color:#b91c1c;
  background:#b91c1c;
  color:#fff
}
.pairing-card {
  margin:20px 0;
  padding:26px;
  border:1px solid #e5e5e5;
  border-radius:24px;
  background:#fff;
  box-shadow:0 10px 28px #0000000c
}
.pairing-card h2 {
  margin:0;
  font-size:22px
}
.pairing-card>p:not(.eyebrow):not(.auth-error) {
  color:#525252;
  font-size:14px;
  line-height:1.7
}
.invite-result {
  display:grid;
  grid-template-columns:1fr auto;
  gap:5px 12px;
  align-items:center;
  padding:15px;
  border-radius:15px;
  background:#f5f5f5
}
.invite-result span {
  color:#737373;
  font-size:12px
}
.invite-result strong {
  font-size:24px;
  letter-spacing:.12em
}
.invite-result button {
  grid-row:1/3;
  grid-column:2;
  border:0;
  border-radius:10px;
  background:#171717;
  color:#fff;
  cursor:pointer;
  font:inherit;
  font-size:12px;
  font-weight:800;
  padding:9px 11px
}
.join-form {
  margin-top:24px;
  padding-top:20px;
  border-top:1px solid #e5e5e5;
  color:#525252;
  font-size:13px;
  font-weight:700
}
.join-form div {
  display:flex;
  gap:8px;
  margin-top:9px
}
.join-form input {
  min-width:0;
  flex:1;
  padding:11px;
  border:1px solid #d4d4d4;
  border-radius:10px;
  background:#fafafa;
  font:inherit;
  text-transform:uppercase
}
.join-form button {
  border:0;
  border-radius:10px;
  background:#262626;
  color:#fff;
  cursor:pointer;
  font:inherit;
  font-weight:800;
  padding:0 14px
}
.invite-modal {
  max-width:420px
}

.calendar-app--dark { background:radial-gradient(circle at top right,#3b2530,transparent 31rem),#171217; color:#f5edf1 }
.calendar-app--dark .back,.calendar-app--dark .calendar-card,.calendar-app--dark .agenda,.calendar-app--dark .composer,.calendar-app--dark .settings-card,.calendar-app--dark .pairing-card { border-color:#453840; background:#241d22; box-shadow:0 10px 28px #00000030 }
.calendar-app--dark .back { color:#f5edf1; background:#302730 }
.calendar-app--dark .eyebrow,.calendar-app--dark .weekdays,.calendar-app--dark .event-detail span,.calendar-app--dark .local-note,.calendar-app--dark .profile-copy,.calendar-app--dark .wishlist-heading>p:last-child { color:#b9a8b0 }
.calendar-app--dark .topbar h1,.calendar-app--dark .settings-card h2,.calendar-app--dark .pairing-card h2,.calendar-app--dark .theme-setting strong { color:#fff }
.calendar-app--dark .month-heading button,.calendar-app--dark .small-add,.calendar-app--dark .composer-heading button { background:#3a2f37; color:#f5edf1 }
.calendar-app--dark .day-cell { color:#f4e8ee }
.calendar-app--dark .day-cell.selected { background:#493542; color:#fff }
.calendar-app--dark .day-cell.holiday:not(.today):not(.muted) { color:#fda4af }
.calendar-app--dark .day-cell.holiday:not(.muted) .holiday-name { color:#fb7185 }
.calendar-app--dark .day-cell.muted,.calendar-app--dark .day-cell.muted.holiday:not(.today),.calendar-app--dark .day-cell.muted .holiday-name { color:#756772 }
.calendar-app--dark .event-row,.calendar-app--dark .empty-day,.calendar-app--dark .theme-setting { border-color:#493b44; background:#30262d; color:#f5edf1 }
.calendar-app--dark .wish-detail h3 { color:#f5edf1 }
.calendar-app--dark .wish-row.completed .wish-detail h3 { color:#91818b }
.calendar-app--dark .empty-day { color:#d8c4ce }
.calendar-app--dark .event-more { border-color:#5d4e58; background:#30262d; color:#d8c4ce }
.calendar-app--dark .holiday-banner { border-color:#5d4e58; background:#30262d; color:#e6d8df }
.calendar-app--dark .composer input,.calendar-app--dark .composer select,.calendar-app--dark .date-control,.calendar-app--dark .settings-card input,.calendar-app--dark .wish-create input,.calendar-app--dark .join-form input { border-color:#5d4e58; background:#30262d; color:#fff; color-scheme:dark }
.calendar-app--dark .composer label,.calendar-app--dark .settings-card label,.calendar-app--dark .pairing-card>p:not(.eyebrow):not(.auth-error),.calendar-app--dark .join-form { color:#d8c4ce }
.calendar-app--dark .sticker-processing { border-color:#5d4e58; background:#30262d; color:#f5edf1 }
.calendar-app--dark .sticker-processing p { color:#b9a8b0 }
.calendar-app--dark .sticker-spinner { border-color:#5d4e58; border-top-color:#f5edf1 }
.calendar-app--dark .theme-setting div>span { color:#b9a8b0 }
.calendar-app--dark .theme-setting button,.calendar-app--dark .invite-from-settings { border-color:#6b5964; background:#241d22; color:#fff }
.calendar-app--dark .theme-setting button:hover { background:#3a2f37 }
.calendar-app--dark .logout-from-settings { border-color:#f87171; background:#241d22; color:#fca5a5 }
.calendar-app--dark .invite-result { background:#30262d }
.calendar-app--dark .join-form { border-color:#493b44 }
.calendar-app--dark .bottom-tabs { border-color:#453840; background:#241d22 }
.calendar-app--dark .bottom-tabs button { color:#b9a8b0 }
.calendar-app--dark .bottom-tabs button.active { background:#3a2f37; color:#fff }
</style>
