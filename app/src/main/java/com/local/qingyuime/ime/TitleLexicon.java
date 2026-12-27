package com.local.qingyuime.ime;

/**
 * Conservative book/film/TV/song title recognition for two common cases:
 * well-known titles are wrapped in 《》 automatically, while ambiguous short
 * titles (e.g. 活着 / 三体 / 围城) need a nearby title cue such as 书/电影/看过.
 *
 * The list is intentionally a curated hand-maintained lexicon: guessing a book
 * title from a general dictionary would turn ordinary words into titles.
 */
public final class TitleLexicon {
    private TitleLexicon() {
    }

    private static final String[] STRONG_TITLES = {
            "仿生人会梦见电子羊吗", "知否知否应是绿肥红瘦", "你想活出怎样的人生", "哈克贝利费恩历险记", "大头儿子和小头爸爸",
            "三生三世十里桃花", "假如给我三天光明", "大明王朝1566", "小萝莉的猴神大叔", "琅琊榜之风起长林",
            "西游记之大圣归来", "赛博朋克边缘行者", "钢铁是怎样炼成的", "三傻大闹宝莱坞", "三生三世枕上书",
            "了不起的盖茨比", "人间正道是沧桑", "全频带阻塞干扰", "八十天环游地球", "卡拉马佐夫兄弟",
            "咖啡王子一号店", "哈尔的移动城堡", "哪吒之魔童闹海", "哪吒之魔童降世", "喜羊羊与灰太狼",
            "嫌疑人X的献身", "安娜·卡列尼娜", "悬崖上的金鱼姬", "我的团长我的团", "新世纪福音战士",
            "机智的医生生活", "机智的监狱生活", "杀死一只知更鸟", "汤姆索亚历险记", "爱丽丝梦游仙境",
            "米老鼠和唐老鸭", "紫罗兰永恒花园", "药屋少女的呢喃", "请回答1988", "请回答1994",
            "请回答1997", "这个杀手不太冷", "邋遢大王奇遇记", "长津湖之水门桥", "霜叶红似二月花",
            "香蜜沉沉烬如霜", "麦田里的守望者", "7号房的礼物", "你好，李焕英", "圆圆的肥皂泡",
            "在细雨中呼喊", "天堂蒜薹之歌", "安娜卡列尼娜", "带上她的眼睛", "当幸福来敲门",
            "我不是潘金莲", "我和我的家乡", "我和我的父辈", "我和我的祖国", "我的野蛮女友",
            "拯救大兵瑞恩", "放牛班的春天", "来自星星的你", "汪汪队立大功", "海边的卡夫卡",
            "肖申克的救赎", "葬送的芙莉莲", "许三观卖血记", "辛德勒的名单", "透明的红萝卜",
            "阅微草堂笔记", "鲁滨逊漂流记", "一千零一夜", "东京梦华录", "九州缥缈录",
            "仙剑奇侠传", "伊豆的舞女", "你好李焕英", "使女的故事", "侏罗纪公园",
            "傲慢与偏见", "克苏鲁神话", "凡人修仙传", "刺杀小说家", "加勒比海盗",
            "华氏451", "历史的天空", "只有芸知道", "名侦探柯南", "哈利·波特",
            "唐人街探案", "唐山大地震", "唐诗三百首", "复仇者联盟", "夏洛特烦恼",
            "天国的阶梯", "太阳的后裔", "妻子的诱惑", "安徒生童话", "宋词三百首",
            "宠物小精灵", "巴黎圣母院", "平凡的世界", "徐霞客游记", "恋恋笔记本",
            "我不是药神", "我的前半生", "战争与和平", "挪威的森林", "搏击俱乐部",
            "搞笑一家人", "摔跤吧爸爸", "攻壳机动队", "时光代理人", "智取威虎山",
            "木偶奇遇记", "格列佛游记", "楚门的世界", "樱桃小丸子", "此间的少年",
            "沉默的真相", "泰坦尼克号", "海上钢琴师", "海底两万里", "湄公河行动",
            "漫长的季节", "疯狂的石头", "疯狂的赛车", "秒速五厘米", "纳尼亚传奇",
            "罗小黑战记", "美丽新世界", "羞羞的铁拳", "舒克和贝塔", "蓝色生死恋",
            "血战钢锯岭", "西虹市首富", "解忧杂货店", "超新星纪元", "进击的巨人",
            "追风筝的人", "速度与激情", "长安三万里", "间谍过家家", "阳光姐妹淘",
            "隐秘的角落", "雪中悍刀行", "风雨哈佛路", "魔女宅急便", "1Q84",
            "三十而已", "三国演义", "上海堡垒", "且听风吟", "世说新语",
            "中国太阳", "丰乳肥臀", "乐府诗集", "乱世佳人", "云南虫谷",
            "人在囧途", "人间失格", "人间词话", "伊索寓言", "假面骑士",
            "儒林外史", "冬季恋歌", "动物庄园", "北京折叠", "十二怒汉",
            "千与千寻", "南海归墟", "变形金刚", "古剑奇谭", "古文观止",
            "吞噬星空", "呼啸山庄", "咒术回战", "哆啦A梦", "哈利波特",
            "哪吒传奇", "四世同堂", "围炉夜话", "地球大炮", "城市猎人",
            "增广贤文", "士兵突击", "声律启蒙", "大话西游", "天工开物",
            "天气之子", "太平广记", "孤独摇滚", "小猪佩奇", "小窗幽记",
            "巫峡棺山", "平家物语", "幽灵公主", "康熙王朝", "延禧攻略",
            "心灵捕手", "心花路放", "怒晴湘西", "怦然心动", "悲惨世界",
            "我机器人", "故事新编", "敦刻尔克", "数码宝贝", "文心雕龙",
            "斗破苍穹", "斗罗大陆", "时间移民", "昆仑神宫", "星球大战",
            "星际穿越", "昭明文选", "朝花夕拾", "未闻花名", "本草纲目",
            "林家铺子", "格林童话", "梦溪笔谈", "武动乾坤", "死亡诗社",
            "流浪地球", "流浪苍穹", "浪漫满屋", "浮生六记", "海绵宝宝",
            "湘行散记", "源氏物语", "灌篮高手", "火影忍者", "灵魂摆渡",
            "爱乐之城", "狂人日记", "独行月球", "生死疲劳", "白蛇缘起",
            "百年孤独", "盗墓笔记", "盗梦空间", "神奇宝贝", "秘密森林",
            "秘密花园", "穆天子传", "笠翁对韵", "红海行动", "继承者们",
            "绿野仙踪", "罗马假日", "美丽心灵", "老人与海", "聊斋志异",
            "致命魔术", "莉可丽丝", "萤火之森", "葫芦兄弟", "藤野先生",
            "蜡笔小新", "西湖梦寻", "觉醒年代", "言叶之庭", "让子弹飞",
            "记忆碎片", "豪杰春香", "资治通鉴", "赡养上帝", "赡养人类",
            "走向共和", "超级战队", "超级飞侠", "足球小将", "还珠格格",
            "铃芽之旅", "银河帝国", "阿Q正传", "阿甘正传", "陶庵梦忆",
            "雍正王朝", "霍比特人", "霸王别姬", "音乐之声", "飞驰人生",
            "骆驼祥子", "鬼灭之刃", "魔女幼熙", "鱿鱼游戏", "黄金原野",
            "黑暗荣耀", "黑暗骑士", "黑猫警长", "龙岭迷窟", "千只鹤",
            "千家诗", "声之形", "大主宰", "大长今", "奥特曼",
            "如懿传", "子不语", "孔乙己", "小别离", "小欢喜",
            "小舍得", "少年派", "山河令", "山海情", "山海经",
            "幽梦影", "庆余年", "微纪元", "指环王", "星辰变",
            "桃花扇", "楚乔传", "檀香刑", "水浒传", "水经注",
            "海贼王", "熊出没", "牡丹亭", "猪猪侠", "猫城记",
            "珍珠港", "琅琊榜", "甄嬛传", "电锯人", "白夜行",
            "白鹿原", "盗火线", "眷思量", "碟中谍", "红楼梦",
            "红高粱", "罪与罚", "老九门", "航海王", "芈月传",
            "花千骨", "苍兰诀", "莲花楼", "菜根谭", "藏海花",
            "蜘蛛侠", "蝙蝠侠", "西厢记", "西游记", "金刚川",
            "金瓶梅", "釜山行", "钢铁侠", "长津湖", "长生殿",
            "阿凡达", "陈情令", "集结号", "风之谷", "鬼吹灯",
            "龙须沟", "仙逆", "元龙", "八佰", "司藤",
            "囧妈", "沙海", "泰囧", "港囧",
    };

    private static final String[] SOFT_TITLES = {
            "夜空中最亮的星", "我的未来不是梦", "月亮代表我的心", "出租车司机", "隐形的翅膀",
            "一九四二", "你的名字", "光辉岁月", "匆匆那年", "千千阙歌",
            "告白气球", "天空之城", "平凡之路", "我的大学", "我的女孩",
            "星星点灯", "海阔天空", "爱如潮水", "猫和老鼠", "球状闪电",
            "甲方乙方", "私人订制", "非诚勿扰", "七里香", "人世间",
            "伪装者", "在人间", "孤勇者", "寄生虫", "小幸运",
            "小王子", "月牙儿", "欢乐颂", "甜蜜蜜", "致青春",
            "蓝莲花", "调音师", "起跑线", "起风了", "辩护人",
            "都挺好", "青花瓷", "三体", "不染", "亮剑",
            "人生", "信仰", "信号", "兄弟", "凉凉",
            "勇气", "十年", "句号", "后来", "听海",
            "呐喊", "味道", "围城", "夜宴", "夜曲",
            "子夜", "宁夏", "开端", "悬崖", "成全",
            "手机", "故乡", "教父", "旅行", "无羁",
            "春蚕", "晴天", "暖暖", "朋友", "未生",
            "水手", "泡沫", "活着", "演员", "潜伏",
            "熔炉", "狂飙", "祝福", "稻香", "童年",
            "简爱", "素媛", "红猪", "红豆", "芳华",
            "茶馆", "赘婿", "边城", "过火", "遮天",
            "酒国", "镜子", "风筝", "高达", "魔戒",
            "龙猫", "龙珠",
    };

    private static final String[] TITLE_CUES = {
            "这本书", "那本书", "书", "小说", "名著", "著作", "作品", "读物",
            "这部电影", "那部电影", "电影", "影片", "片子", "电视剧", "电视", "剧",
            "动画", "动漫", "漫画", "节目", "综艺", "纪录片", "歌曲", "歌", "音乐",
            "专辑", "单曲", "片名", "书名", "歌名", "读过", "读了", "读", "看过",
            "看了", "看", "听过", "听了", "听", "喜欢", "爱", "主演", "导演", "作者",
            "写的", "唱的", "上映", "播出", "翻拍", "改编", "饰演", "扮演", "唱了",
            "演了", "一首", "这首", "那首", "名字叫", "名叫", "名为", "叫做", "叫",
    };

    /** Characters which may follow a soft title without making it part of a longer term. */
    private static final String SOFT_SUFFIX_ALLOWED =
            "的了着过是很好真也太都就还又才只不没有和与跟及或而但可却把被让使给比像如说讲读看听写拍演"
            + "我你他她它们这那哪谁啥咋个部本首篇张条支只位件种些样里中上下前后内外时候之于为以到从向往对关因所再未别"
            + "更最非常十分较挺满快慢坏大小多少高低长短新旧老年月日天号点岁次遍回趟起来去走跑学教研考评价解答想"
            + "想要会能可愿意敢肯同改版续集卷册作主吧呢啊呀吗嘛";

    public static String wrapTitles(String text) {
        if (text == null || text.isEmpty()) return text;
        String s = replaceQuotedTitles(text);
        StringBuilder out = new StringBuilder(s.length() + 16);
        boolean inBook = false;
        int n = s.length();
        int i = 0;
        while (i < n) {
            char c = s.charAt(i);
            if (c == '《') {
                inBook = true;
                out.append(c);
                i++;
                continue;
            }
            if (c == '》') {
                inBook = false;
                out.append(c);
                i++;
                continue;
            }
            if (inBook) {
                out.append(c);
                i++;
                continue;
            }
            String matched = null;
            for (String t : STRONG_TITLES) {
                if (s.startsWith(t, i)) {
                    matched = t;
                    break;
                }
            }
            if (matched == null) {
                for (String t : SOFT_TITLES) {
                    if (s.startsWith(t, i) && softTitleAllowed(s, i, t)) {
                        matched = t;
                        break;
                    }
                }
            }
            if (matched != null) {
                out.append('《').append(matched).append('》');
                i += matched.length();
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }

    private static String replaceQuotedTitles(String text) {
        if (text.indexOf('“') < 0 && text.indexOf('"') < 0 && text.indexOf('「') < 0) {
            return text;
        }
        String result = text;
        for (String t : STRONG_TITLES) {
            result = replaceQuoted(result, t);
        }
        for (String t : SOFT_TITLES) {
            result = replaceQuoted(result, t);
        }
        return result;
    }

    private static String replaceQuoted(String text, String title) {
        String replacement = "《" + title + "》";
        String[] quoted = {
                "“" + title + "”",
                "\"" + title + "\"",
                "「" + title + "」"
        };
        for (String q : quoted) {
            if (text.contains(q)) text = text.replace(q, replacement);
        }
        return text;
    }

    private static boolean softTitleAllowed(String text, int start, String title) {
        int end = start + title.length();
        int n = text.length();
        boolean nextAllowed = end >= n;
        if (!nextAllowed) {
            char next = text.charAt(end);
            if (isBoundaryChar(next)
                    || SOFT_SUFFIX_ALLOWED.indexOf(next) >= 0
                    || cueAtStartOfAfter(text, end)) {
                nextAllowed = true;
            }
        }
        if (!nextAllowed) return false;
        return cueInWindowBefore(text, start) || cueInWindowAfter(text, end);
    }

    private static boolean cueInWindowBefore(String text, int start) {
        int from = Math.max(0, start - 24);
        for (int i = start - 1; i >= from; i--) {
            char c = text.charAt(i);
            if (isClauseSeparator(c)) {
                from = i + 1;
                break;
            }
        }
        return hasCue(text, from, start);
    }

    private static boolean cueInWindowAfter(String text, int end) {
        int to = Math.min(text.length(), end + 16);
        for (int i = end; i < to; i++) {
            char c = text.charAt(i);
            if (isClauseSeparator(c)) {
                to = i;
                break;
            }
        }
        return hasCue(text, end, to);
    }

    private static boolean cueAtStartOfAfter(String text, int end) {
        for (String cue : TITLE_CUES) {
            if (text.startsWith(cue, end)) return true;
        }
        return false;
    }

    private static boolean hasCue(String text, int from, int to) {
        if (to <= from) return false;
        for (String cue : TITLE_CUES) {
            int idx = text.indexOf(cue, from);
            if (idx >= from && idx + cue.length() <= to) return true;
        }
        return false;
    }

    private static boolean isClauseSeparator(char c) {
        return c == '。' || c == '！' || c == '？' || c == '；' || c == '，'
                || c == '.' || c == '!' || c == '?' || c == ';' || c == ','
                || c == '\n' || c == '\r';
    }

    private static boolean isBoundaryChar(char c) {
        if (Character.isWhitespace(c)) return true;
        int type = Character.getType(c);
        return type == Character.OTHER_PUNCTUATION
                || type == Character.END_PUNCTUATION
                || type == Character.START_PUNCTUATION
                || type == Character.FINAL_QUOTE_PUNCTUATION
                || type == Character.INITIAL_QUOTE_PUNCTUATION
                || type == Character.CONNECTOR_PUNCTUATION;
    }
}
