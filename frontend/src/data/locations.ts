import type { LocationPoint } from '@/types'

/**
 * 演示点位数据：中国文学地标（名篇发生地 / 文人足迹 / 古籍发源地 / 民间传说地）
 * 接入后端后由 GET /api/locations/map 返回，结构与 api-spec.md 保持一致
 */
export const LOCATIONS: LocationPoint[] = [
  { id: 1, name: '黄鹤楼', latitude: 30.5433, longitude: 114.3011, checkinCount: 328, sourceType: 2, status: 1, dynasty: '隋唐', genre: '诗词', tags: ['名篇发生地', '楼阁'], works: [{ id: 1, title: '黄鹤楼' }, { id: 2, title: '黄鹤楼送孟浩然之广陵' }], reason: '崔颢登楼题诗、李白为之搁笔之地，江南三大名楼之首，俯瞰长江与武汉三镇。' },
  { id: 2, name: '滕王阁', latitude: 28.6846, longitude: 115.876, checkinCount: 215, sourceType: 2, status: 1, dynasty: '隋唐', genre: '散文', tags: ['名篇发生地', '楼阁'], works: [{ id: 3, title: '滕王阁序' }], reason: '王勃即席而作"落霞与孤鹜齐飞"，赣江东岸，豫章古郡。' },
  { id: 3, name: '岳阳楼', latitude: 29.3719, longitude: 113.0953, checkinCount: 302, sourceType: 2, status: 1, dynasty: '宋元', genre: '散文', tags: ['名篇发生地', '楼阁'], works: [{ id: 4, title: '岳阳楼记' }], reason: '"先天下之忧而忧"的诞生地，洞庭湖畔仅存的清代木构名楼。' },
  { id: 4, name: '兰亭', latitude: 29.8846, longitude: 120.7064, checkinCount: 189, sourceType: 2, status: 1, dynasty: '魏晋', genre: '散文', tags: ['文人足迹', '园林'], works: [{ id: 5, title: '兰亭集序' }], reason: '王羲之曲水流觞、挥毫《兰亭集序》之雅集故地，会稽山阴。' },
  { id: 5, name: '赤壁矶', latitude: 30.4486, longitude: 114.8826, checkinCount: 96, sourceType: 1, status: 1, dynasty: '宋元', genre: '诗词', tags: ['名篇发生地', '江湖'], works: [{ id: 6, title: '念奴娇·赤壁怀古' }], reason: '苏轼两游此地写下赤壁怀古与前后赤壁赋，实为黄州赤鼻矶。' },
  { id: 6, name: '杜甫草堂', latitude: 30.6598, longitude: 104.0223, checkinCount: 415, sourceType: 2, status: 1, dynasty: '隋唐', genre: '诗词', tags: ['文人足迹', '故居'], works: [{ id: 7, title: '茅屋为秋风所破歌' }], reason: '杜甫流寓成都时的故居，"安得广厦千万间"由此发出。' },
  { id: 7, name: '白帝城', latitude: 31.0406, longitude: 109.5782, checkinCount: 178, sourceType: 1, status: 1, dynasty: '隋唐', genre: '诗词', tags: ['名篇发生地', '古城'], works: [{ id: 8, title: '早发白帝城' }], reason: '"朝辞白帝彩云间"的瞿塘峡口古城，亦是刘备托孤之地。' },
  { id: 8, name: '鹳雀楼', latitude: 34.829, longitude: 110.2968, checkinCount: 167, sourceType: 2, status: 1, dynasty: '隋唐', genre: '诗词', tags: ['名篇发生地', '楼阁'], works: [{ id: 9, title: '登鹳雀楼' }], reason: '"欲穷千里目"所咏之楼，黄河东岸，四大名楼中最高。' },
  { id: 9, name: '桃花源', latitude: 28.9366, longitude: 111.4877, checkinCount: 143, sourceType: 1, status: 1, dynasty: '魏晋', genre: '散文', tags: ['名篇发生地', '自然山水'], works: [{ id: 10, title: '桃花源记' }], reason: '陶渊明笔下武陵渔人所入秘境，沅江畔秦溪桃源。' },
  { id: 10, name: '断桥残雪', latitude: 30.2639, longitude: 120.156, checkinCount: 520, sourceType: 2, status: 1, dynasty: '明清', genre: '小说', tags: ['民间传说地', '桥梁'], works: [{ id: 11, title: '白蛇传' }], reason: '白娘子与许仙相会之桥，西湖十景之一。' },
  { id: 11, name: '北京大观园', latitude: 39.8764, longitude: 116.352, checkinCount: 233, sourceType: 2, status: 1, dynasty: '明清', genre: '小说', tags: ['名篇发生地', '园林'], works: [{ id: 12, title: '红楼梦' }], reason: '为拍摄 87 版《红楼梦》而建的仿古园林，宝玉与金陵诸芳的居所。' },
  { id: 12, name: '茶峒古镇', latitude: 28.6348, longitude: 109.3912, checkinCount: 87, sourceType: 1, status: 1, dynasty: '现当代', genre: '小说', tags: ['名篇发生地', '古镇'], works: [{ id: 13, title: '边城' }], reason: '沈从文《边城》原型地，湘黔渝交界，清水江畔拉拉渡。' },
  { id: 13, name: '鲁迅故里', latitude: 29.9934, longitude: 120.5924, checkinCount: 486, sourceType: 2, status: 1, dynasty: '现当代', genre: '小说', tags: ['文人足迹', '故居'], works: [{ id: 14, title: '阿Q正传' }], reason: '迅哥儿的三味书屋与百草园，阿Q、孔乙己生长的鲁镇原型。' },
  { id: 14, name: '蒲松龄故居', latitude: 36.6263, longitude: 117.9167, checkinCount: 92, sourceType: 1, status: 1, dynasty: '明清', genre: '小说', tags: ['文人足迹', '故居'], works: [{ id: 15, title: '聊斋志异' }], reason: '柳泉居士设茶采风之处，《聊斋》狐妖书生由此而出。' },
  { id: 15, name: '大明湖', latitude: 36.6747, longitude: 117.0252, checkinCount: 134, sourceType: 1, status: 1, dynasty: '明清', genre: '小说', tags: ['名篇发生地', '江湖'], works: [{ id: 16, title: '老残游记' }], reason: '"四面荷花三面柳，一城山色半城湖"，老残笔下的济南明珠。' },
  { id: 16, name: '老舍故居·丹柿小院', latitude: 39.9338, longitude: 116.416, checkinCount: 121, sourceType: 1, status: 1, dynasty: '现当代', genre: '戏曲', tags: ['文人足迹', '故居'], works: [{ id: 17, title: '茶馆' }], reason: '老舍写下《茶馆》的小院，院中柿树犹在。' },
  { id: 17, name: '萧红故居', latitude: 46.129, longitude: 126.588, checkinCount: 64, sourceType: 1, status: 1, dynasty: '现当代', genre: '小说', tags: ['文人足迹', '故居'], works: [{ id: 18, title: '呼兰河传' }], reason: '呼兰河畔的萧红故居，后花园与祖父的屋子。' },
  { id: 18, name: '白鹿原', latitude: 34.0908, longitude: 109.1, checkinCount: 76, sourceType: 1, status: 1, dynasty: '现当代', genre: '小说', tags: ['名篇发生地', '乡村'], works: [{ id: 19, title: '白鹿原' }], reason: '陈忠实笔下白鹿两家的原坡，灞河之上。' },
  { id: 19, name: '双水村', latitude: 36.857, longitude: 110.023, checkinCount: 68, sourceType: 1, status: 1, dynasty: '现当代', genre: '小说', tags: ['名篇发生地', '乡村'], works: [{ id: 20, title: '平凡的世界' }], reason: '《平凡的世界》双水村原型郭家沟，窑洞与山峁。' },
  { id: 20, name: '芙蓉镇', latitude: 28.73, longitude: 109.85, checkinCount: 110, sourceType: 1, status: 1, dynasty: '现当代', genre: '小说', tags: ['名篇发生地', '古镇'], works: [{ id: 21, title: '芙蓉镇' }], reason: '挂在瀑布上的千年古镇，因古华同名小说由王村更名。' },
  { id: 21, name: '司马迁祠', latitude: 35.454, longitude: 110.448, checkinCount: 95, sourceType: 2, status: 1, dynasty: '先秦两汉', genre: '史传', tags: ['古籍发源地', '祠庙'], works: [{ id: 22, title: '史记' }], reason: '史圣长眠之地，芝川镇黄河岸边的太史公祠。' },
  { id: 22, name: '汤显祖纪念馆', latitude: 27.982, longitude: 116.36, checkinCount: 58, sourceType: 1, status: 1, dynasty: '明清', genre: '戏曲', tags: ['文人足迹', '纪念馆'], works: [{ id: 23, title: '牡丹亭' }], reason: '"情不知所起，一往而深"，临川四梦之《牡丹亭》。' },
  { id: 23, name: '石林', latitude: 24.818, longitude: 103.318, checkinCount: 152, sourceType: 1, status: 1, dynasty: '明清', genre: '诗词', tags: ['民间传说地', '自然山水'], works: [{ id: 24, title: '阿诗玛' }], reason: '阿诗玛化身的石峰，撒尼人世代传唱的叙事长诗。' },
  { id: 24, name: '沈园', latitude: 29.989, longitude: 120.594, checkinCount: 141, sourceType: 1, status: 1, dynasty: '宋元', genre: '诗词', tags: ['文人足迹', '园林'], works: [{ id: 25, title: '钗头凤·红酥手' }], reason: '陆游与唐琬题《钗头凤》之地，孤鹤轩前惊鸿照影。' },
]
