/*
   Licensed to the Apache Software Foundation (ASF) under one or more
   contributor license agreements.  See the NOTICE file distributed with
   this work for additional information regarding copyright ownership.
   The ASF licenses this file to You under the Apache License, Version 2.0
   (the "License"); you may not use this file except in compliance with
   the License.  You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
*/
var showControllersOnly = false;
var seriesFilter = "";
var filtersOnlySampleSeries = true;

/*
 * Add header in statistics table to group metrics by category
 * format
 *
 */
function summaryTableHeader(header) {
    var newRow = header.insertRow(-1);
    newRow.className = "tablesorter-no-sort";
    var cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Requests";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 3;
    cell.innerHTML = "Executions";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 7;
    cell.innerHTML = "Response Times (ms)";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 1;
    cell.innerHTML = "Throughput";
    newRow.appendChild(cell);

    cell = document.createElement('th');
    cell.setAttribute("data-sorter", false);
    cell.colSpan = 2;
    cell.innerHTML = "Network (KB/sec)";
    newRow.appendChild(cell);
}

/*
 * Populates the table identified by id parameter with the specified data and
 * format
 *
 */
function createTable(table, info, formatter, defaultSorts, seriesIndex, headerCreator) {
    var tableRef = table[0];

    // Create header and populate it with data.titles array
    var header = tableRef.createTHead();

    // Call callback is available
    if(headerCreator) {
        headerCreator(header);
    }

    var newRow = header.insertRow(-1);
    for (var index = 0; index < info.titles.length; index++) {
        var cell = document.createElement('th');
        cell.innerHTML = info.titles[index];
        newRow.appendChild(cell);
    }

    var tBody;

    // Create overall body if defined
    if(info.overall){
        tBody = document.createElement('tbody');
        tBody.className = "tablesorter-no-sort";
        tableRef.appendChild(tBody);
        var newRow = tBody.insertRow(-1);
        var data = info.overall.data;
        for(var index=0;index < data.length; index++){
            var cell = newRow.insertCell(-1);
            cell.innerHTML = formatter ? formatter(index, data[index]): data[index];
        }
    }

    // Create regular body
    tBody = document.createElement('tbody');
    tableRef.appendChild(tBody);

    var regexp;
    if(seriesFilter) {
        regexp = new RegExp(seriesFilter, 'i');
    }
    // Populate body with data.items array
    for(var index=0; index < info.items.length; index++){
        var item = info.items[index];
        if((!regexp || filtersOnlySampleSeries && !info.supportsControllersDiscrimination || regexp.test(item.data[seriesIndex]))
                &&
                (!showControllersOnly || !info.supportsControllersDiscrimination || item.isController)){
            if(item.data.length > 0) {
                var newRow = tBody.insertRow(-1);
                for(var col=0; col < item.data.length; col++){
                    var cell = newRow.insertCell(-1);
                    cell.innerHTML = formatter ? formatter(col, item.data[col]) : item.data[col];
                }
            }
        }
    }

    // Add support of columns sort
    table.tablesorter({sortList : defaultSorts});
}

$(document).ready(function() {

    // Customize table sorter default options
    $.extend( $.tablesorter.defaults, {
        theme: 'blue',
        cssInfoBlock: "tablesorter-no-sort",
        widthFixed: true,
        widgets: ['zebra']
    });

    var data = {"OkPercent": 98.09718969555036, "KoPercent": 1.9028103044496487};
    var dataset = [
        {
            "label" : "FAIL",
            "data" : data.KoPercent,
            "color" : "#FF6347"
        },
        {
            "label" : "PASS",
            "data" : data.OkPercent,
            "color" : "#9ACD32"
        }];
    $.plot($("#flot-requests-summary"), dataset, {
        series : {
            pie : {
                show : true,
                radius : 1,
                label : {
                    show : true,
                    radius : 3 / 4,
                    formatter : function(label, series) {
                        return '<div style="font-size:8pt;text-align:center;padding:2px;color:white;">'
                            + label
                            + '<br/>'
                            + Math.round10(series.percent, -2)
                            + '%</div>';
                    },
                    background : {
                        opacity : 0.5,
                        color : '#000'
                    }
                }
            }
        },
        legend : {
            show : true
        }
    });

    // Creates APDEX table
    createTable($("#apdexTable"), {"supportsControllersDiscrimination": true, "overall": {"data": [0.9809319778582074, 500, 1500, "Total"], "isController": false}, "titles": ["Apdex", "T (Toleration threshold)", "F (Frustration threshold)", "Label"], "items": [{"data": [0.0, 500, 1500, "Kontrol - yatirma hesabi bakiyesi"], "isController": false}, {"data": [1.0, 500, 1500, "Kontrol - transfer hesabi A bakiyesi"], "isController": false}, {"data": [1.0, 500, 1500, "Hazirlik - transfer hesabi B ac (10000 TL)"], "isController": false}, {"data": [1.0, 500, 1500, "Hazirlik - transfer hesabi A ac (10000 TL)"], "isController": false}, {"data": [0.9619123931623932, 500, 1500, "B - Transfer B -> A 1 TL"], "isController": false}, {"data": [0.0, 500, 1500, "Kontrol - transfer hesabi B bakiyesi"], "isController": false}, {"data": [0.9619646281696144, 500, 1500, "B - Transfer A -> B 1 TL"], "isController": false}, {"data": [0.5, 500, 1500, "Hazirlik - yatirma hesabi ac (PREMIUM, 0 TL)"], "isController": false}, {"data": [0.9999734381640459, 500, 1500, "A - Para yatir 10 TL"], "isController": false}]}, function(index, item){
        switch(index){
            case 0:
                item = item.toFixed(3);
                break;
            case 1:
            case 2:
                item = formatDuration(item);
                break;
        }
        return item;
    }, [[0, 0]], 3);

    // Create statistics table
    createTable($("#statisticsTable"), {"supportsControllersDiscrimination": true, "overall": {"data": ["Total", 37576, 715, 1.9028103044496487, 145.859245262933, 120, 894, 139.0, 169.0, 192.0, 243.0, 303.6002844030767, 224.94703106315848, 78.70053970685072], "isController": false}, "titles": ["Label", "#Samples", "FAIL", "Error %", "Average", "Min", "Max", "Median", "90th pct", "95th pct", "99th pct", "Transactions/s", "Received", "Sent"], "items": [{"data": ["Kontrol - yatirma hesabi bakiyesi", 1, 1, 100.0, 298.0, 298, 298, 298.0, 298.0, 298.0, 298.0, 3.3557046979865772, 2.674077181208054, 0.6488569630872484], "isController": false}, {"data": ["Kontrol - transfer hesabi A bakiyesi", 1, 0, 0.0, 138.0, 138, 138, 138.0, 138.0, 138.0, 138.0, 7.246376811594203, 5.696614583333333, 1.4011548913043477], "isController": false}, {"data": ["Hazirlik - transfer hesabi B ac (10000 TL)", 1, 0, 0.0, 206.0, 206, 206, 206.0, 206.0, 206.0, 206.0, 4.854368932038835, 3.8825470266990294, 1.3652912621359223], "isController": false}, {"data": ["Hazirlik - transfer hesabi A ac (10000 TL)", 1, 0, 0.0, 160.0, 160, 160, 160.0, 160.0, 160.0, 160.0, 6.25, 4.962158203125, 1.7578125], "isController": false}, {"data": ["B - Transfer B -> A 1 TL", 9360, 356, 3.8034188034188032, 145.81399572649573, 120, 517, 139.0, 169.0, 191.9499999999989, 236.0, 156.490336387347, 107.40244563172942, 44.31855229719789], "isController": false}, {"data": ["Kontrol - transfer hesabi B bakiyesi", 1, 1, 100.0, 150.0, 150, 150, 150.0, 150.0, 150.0, 150.0, 6.666666666666667, 5.2734375, 1.2890625], "isController": false}, {"data": ["B - Transfer A -> B 1 TL", 9386, 357, 3.8035371830385682, 146.9097592158529, 121, 471, 139.0, 171.0, 197.0, 257.0, 156.09512722434724, 107.13041664934309, 44.20662782720771], "isController": false}, {"data": ["Hazirlik - yatirma hesabi ac (PREMIUM, 0 TL)", 1, 0, 0.0, 894.0, 894, 894, 894.0, 894.0, 894.0, 894.0, 1.1185682326621924, 0.8979131711409396, 0.31568966722595077], "isController": false}, {"data": ["A - Para yatir 10 TL", 18824, 0, 0.0, 145.30636421589506, 120, 697, 140.0, 161.0, 175.0, 261.0, 313.09149576701094, 249.0023219327462, 73.68657273422816], "isController": false}]}, function(index, item){
        switch(index){
            // Errors pct
            case 3:
                item = item.toFixed(2) + '%';
                break;
            // Mean
            case 4:
            // Mean
            case 7:
            // Median
            case 8:
            // Percentile 1
            case 9:
            // Percentile 2
            case 10:
            // Percentile 3
            case 11:
            // Throughput
            case 12:
            // Kbytes/s
            case 13:
            // Sent Kbytes/s
                item = item.toFixed(2);
                break;
        }
        return item;
    }, [[0, 0]], 0, summaryTableHeader);

    // Create error table
    createTable($("#errorsTable"), {"supportsControllersDiscrimination": false, "titles": ["Type of error", "Number of errors", "% in errors", "% in all samples"], "items": [{"data": ["TUTARSIZLIK: Senaryo A | basarili yatirma = 18824 | beklenen bakiye = 188240 | gercek bakiye = 117250.0", 1, 0.13986013986013987, 0.0026612731530764318], "isController": false}, {"data": ["TUTARSIZLIK: Senaryo B | basarili transfer = 18033 | A = 9991.0 | B = 10023.0 | toplam = 20014.0 | beklenen = 20000", 1, 0.13986013986013987, 0.0026612731530764318], "isController": false}, {"data": ["500/Internal Server Error", 713, 99.72027972027972, 1.897487758143496], "isController": false}]}, function(index, item){
        switch(index){
            case 2:
            case 3:
                item = item.toFixed(2) + '%';
                break;
        }
        return item;
    }, [[1, 1]]);

        // Create top5 errors by sampler
    createTable($("#top5ErrorsBySamplerTable"), {"supportsControllersDiscrimination": false, "overall": {"data": ["Total", 37576, 715, "500/Internal Server Error", 713, "TUTARSIZLIK: Senaryo A | basarili yatirma = 18824 | beklenen bakiye = 188240 | gercek bakiye = 117250.0", 1, "TUTARSIZLIK: Senaryo B | basarili transfer = 18033 | A = 9991.0 | B = 10023.0 | toplam = 20014.0 | beklenen = 20000", 1, "", "", "", ""], "isController": false}, "titles": ["Sample", "#Samples", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors", "Error", "#Errors"], "items": [{"data": ["Kontrol - yatirma hesabi bakiyesi", 1, 1, "TUTARSIZLIK: Senaryo A | basarili yatirma = 18824 | beklenen bakiye = 188240 | gercek bakiye = 117250.0", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}, {"data": ["B - Transfer B -> A 1 TL", 9360, 356, "500/Internal Server Error", 356, "", "", "", "", "", "", "", ""], "isController": false}, {"data": ["Kontrol - transfer hesabi B bakiyesi", 1, 1, "TUTARSIZLIK: Senaryo B | basarili transfer = 18033 | A = 9991.0 | B = 10023.0 | toplam = 20014.0 | beklenen = 20000", 1, "", "", "", "", "", "", "", ""], "isController": false}, {"data": ["B - Transfer A -> B 1 TL", 9386, 357, "500/Internal Server Error", 357, "", "", "", "", "", "", "", ""], "isController": false}, {"data": [], "isController": false}, {"data": [], "isController": false}]}, function(index, item){
        return item;
    }, [[0, 0]], 0);

});
