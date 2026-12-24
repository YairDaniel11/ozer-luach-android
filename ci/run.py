from lib import *
P = 'il.ozerishi.luach'; PART = sys.argv[2]
start(); install(KIT); kit()
def evs(name):
    time.sleep(1); f = pull('/data/data/%s/databases/luach.db' % P, name); t = [r[0] for r in rows(f, "select name from sqlite_master where type='table' and name not like 'android%' and name not like 'sqlite%'")]
    return {x: rows(f, 'select * from %s order by 1' % x) for x in t}
def settings(q=None): 
    launch(P)
    if API < 21: key(MENU, w=1.5)
    tap('הגדרות'); time.sleep(1)
    if q: return tap(q, scroll=True)
def button(q):
    b = [n for n in nodes() if tx(n) == q]; tapn(b[-1]) if b else check('button ' + q, False)
clock('2026-12-24 10:00:00')
if PART == 'update':
    install(OLD, P); check('old version', version(P), 'v1.5')
    for t in ('יום הולדת', 'פגישה'):
        launch(P); key(LEFT, w=1); key(LEFT, w=1); key(9, w=2); write(t); scroll_to('שמירה', True); button('שמירה'); time.sleep(1)
    settings('עיר לזמני היום'); x = scroll_to('בני ברק', n=8) or scroll_to('חיפה', n=8); tapn(x) if x is not None else None
    settings('הדלקת נרות'); o = [n for n in nodes() if tx(n).startswith('○')]; tapn(o[-1]) if o else None
    launch(P); shot('1-old-main'); key(12, w=2); shot('1-old-day'); launch(P); key(15, w=2); shot('1-old-list'); t0 = texts(); say('  ', t0)
    a, pa = evs('old.db'), prefs(P, 'luach'); say('  ', a, pa); check('two events', max(len(v) for v in a.values()), 2)
    check('install over', install(NEW, P)); check('new version', version(P), 'v1.6')
    al = sh('dumpsys alarm'); check('alarm after update, app not opened', P in al)
    launch(P); shot('2-new-main'); key(15, w=2); shot('2-new-list'); check('same list', texts(), t0)
    b, pb = evs('new.db'), prefs(P, 'luach'); check('events identical', b, a); ch = {k: (v, pb.get(k)) for k, v in pa.items() if pb.get(k) != v}; say('  changed', ch); check('settings kept', [k for k in ch if 'update' not in k and 'screen' not in k and k != 'last_fired'], [])
    finish(P)
install(NEW, P); check('version', version(P), 'v1.6')
if PART == 'main':
    launch(P); shot('1-main'); key(12, w=2); shot('2-day'); t = texts(); say('  ', t); check('two buttons', (has('זמני היום - '), has('לימוד יומי', True)), (True, True))
    if API < 21: check('key: to zmanim', keys_to('זמני היום')); key(CENTER, w=2)
    else: tap('זמני היום - ')
    shot('3-zmanim'); t = texts(); say('  ', t); check('zmanim', any(re.fullmatch(r'\d\d:\d\d', x) for x in t)); sub = [x for x in t if '2026' in x]
    key(LEFT, w=1) if API < 21 else tap('היום הבא'); t2 = [x for x in texts() if '2026' in x]; check('left: next day', sub != t2 and '25' in str(t2)); key(BACK, w=2)
    if API < 21: keys_to('לימוד יומי'); key(CENTER, w=2)
    else: tap('לימוד יומי', True)
    shot('4-limud'); t = texts(); say('  ', t); check('halacha line', any(x.startswith('משנ"ב') for x in t)); [swipe() for _ in range(2)]; shot('4-limud-b'); t += texts(); say('  ', t)
    check('limud lines', [q in str(t) for q in ('דף יומי בבלי', 'עמוד יומי', 'דף יומי בהלכה', 'ירושלמי', 'משנה יומית', '3 פרקים', 'פרק אחד', 'חודשי', 'שבועי')], [True] * 9)
    say('== back to the last screen'); key(HOME, w=2); sh('am kill ' + P); time.sleep(1); say('  pid', sh('pidof ' + P if API >= 24 else 'ps | grep ' + P).strip()); sh('am start -n %s/.MainActivity' % P); time.sleep(4); shot('5-restored-task'); check('after kill: limud window', has('דף יומי בבלי'))
    key(HOME, w=1); sh('am kill ' + P); sh('am start --activity-clear-task -n %s/.MainActivity' % P); time.sleep(4); shot('5-restored'); check('after the task was cleared: limud window', has('דף יומי בבלי')); key(BACK, w=1.5); check('back: day', has('אירוע חדש')); key(BACK, w=1.5); check('back: month', find('לימוד יומי', True), None); shot('5-month')
    say('== new event'); launch(P); key(9, w=2); write('אירוע בדיקה'); shot('6-new'); key(DOWN, w=1); write('הערה'); key(DOWN, w=2); key(DOWN, w=1) if find('באיזו שעה') is None else None
    shot('7-ask'); check('asks for the hour', has('באיזו שעה להתריע')); check('captions', (has('שעות', True), has('דקות', True)), (True, True))
    say('  focus', ftext()); key(7, 9 + 1, w=0.7); shot('7-typed'); key(CENTER, w=1.5) if False else None
    b = [n for n in nodes() if tx(n) == 'בוצע']; tapn(b[-1]); shot('8-chosen'); say('  ', texts()); scroll_to('שמירה', True); button('שמירה'); time.sleep(1.5)
    launch(P); key(12, w=2); check('event on the day', has('אירוע בדיקה')); tap('אירוע בדיקה'); time.sleep(1); shot('9-edit'); key(DOWN, DOWN, w=1); check('existing event: no question', find('באיזו שעה'), None)
    x = scroll_to('ביטול', True, 5); write(' שינוי') if False else None
    say('== leaving without saving'); launch(P); key(9, w=2); write('לא לשמור'); kit(False); key(BACK, w=1.5); shot('10-leave'); check('question', has('יציאה בלי שמירה?')); button('יציאה בלי שמירה'); launch(P); key(15, w=2); check('not saved', find('לא לשמור'), None)
    if API >= 21: launch(P); shot('10-touch'); tap('תפריט'); shot('10-menu'); check('touch menu', has('עבור אל')); key(BACK)
    say('== settings'); settings(); scroll_to('שעת התראה באירוע חדש'); shot('11-settings'); check('new rows', (scroll_to('שעת התראה באירוע חדש') is not None, scroll_to('בחירת שעת ההתראה באירוע חדש') is not None), (True, True)); tap('בחירת שעת ההתראה באירוע חדש'); shot('11-ask'); pick('רק בלחיצה'); launch(P); key(9, w=2); write('ב'); key(DOWN, DOWN, w=1.5); check('turned off: no question', find('באיזו שעה'), None); shot('12-noask')
    settings('עדכון גרסה'); time.sleep(6); shot('13-update'); say('  update:', texts()[-5:]); key(BACK); sh('am start -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:' + P); time.sleep(3); shot('14-icon')
if PART == 'remind':
    say('== the reminder rings at the chosen hour'); launch(P); key(9, w=2); write('תזכורת לבדיקה'); tap('שעת התראה', True, scroll=True) if API >= 21 else (key(DOWN, DOWN, w=1.5))
    check('hour window', has('באיזו שעה')); key(8, 8 + 0, w=0.5) if False else None
    for c in '1015': key(7 + int(c), w=0.4)
    shot('1-hour'); say('  ', texts()); b = [n for n in nodes() if tx(n) == 'בוצע']; tapn(b[-1]); check('10:15 chosen', has('10:15')); scroll_to('שמירה', True); button('שמירה'); time.sleep(1.5); sh('am force-stop nothing'); key(HOME)
    clock('2026-12-24 10:14:30'); time.sleep(50); shot('2-after'); shade('תזכורת לבדיקה'); shot('2-shade'); check('notification', has('תזכורת לבדיקה')); key(BACK)
    say('== import from the Hebrew calendar 2.0.4 address'); settings('ייבוא מ-'); time.sleep(1); shot('3-import'); say('  ', texts()); check('preview', (has('אירוע א'), has('אירוע ב'), has('אירוע ג')), (True,) * 3); button('ייבוא'); time.sleep(1.5); shot('3-done'); check('imported', has('יובאו 3 אירועים')); key(BACK)
    launch(P); key(15, w=2); shot('4-list'); check('in the list', (has('אירוע א'), has('אירוע ג')), (True, True))
    settings('גיבוי עכשיו'); time.sleep(1.5); shot('5-backup'); check('backup', has('luach-backup') or has('נשמר')); 
finish(P)
