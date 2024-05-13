58xueke.cn
package com.itheima.wms.common.utils;

import java.util.ArrayList;
import java.util.List;

public class ArrayUtils {
    /**
     * 按指定大小，分隔集合，将集合按规定个数分为n个部分
     *
     * @param list
     * @param num  集合个数
     * @return
     */
    public static <T> List<List<T>> splitList(List<T> list, int num) {
        if (list == null || list.size() == 0 || num < 1) {
            return null;
        }
        //返回结果
        List<List<T>> result = new ArrayList<List<T>>();
        //传入集合长度
        int size = list.size();
        //分隔后的集合长度
        int count = size / num;
        for (int i = 0; i < (num + 1); i++) {
            List<T> subList = list.subList(i * count, ((i + 1) * count > size ? size : count * (i + 1)));
            result.add(subList);
        }
        return result;
    }
}
