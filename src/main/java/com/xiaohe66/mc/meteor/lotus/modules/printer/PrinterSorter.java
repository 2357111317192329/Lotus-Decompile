package com.xiaohe66.mc.meteor.lotus.modules.printer;

import java.util.Comparator;
import java.util.List;

public enum PrinterSorter {
    远处 {
        @Override
        public void sort(List<PrinterBlockState> blocks) {
            blocks.sort((x, y) -> Double.compare(y.getDistance(), x.getDistance()));
        }
    },
    近处 {
        @Override
        public void sort(List<PrinterBlockState> blocks) {
            blocks.sort(Comparator.comparingDouble(BlockPosWarp::getDistance));
        }
    };

    public abstract void sort(List<PrinterBlockState> blocks);
}
