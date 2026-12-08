package com.xiaohe66.mc.meteor.lotus.modules.clearup;

import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;

/**
 * 排序去重键：物品（含名称）+ 界伏盒内容键。
 */
public record ItemClearUpEntry(ItemBo itemBo, String contentKey) {
}
