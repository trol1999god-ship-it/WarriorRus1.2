package org.rabochaya.projects;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Arrays;

/** Keeps the existing format shortcuts and opens one searchable EPSG catalogue for every coordinate entry. */
final class CoordinatePicker extends Spinner {
    static final String MORE="Другие системы (EPSG)…";
    static final int PROJECT=-2;
    interface Change {void choose(int format);}

    private final Activity owner;
    private final String[] formats;
    private final boolean searchModes;
    private final boolean chooseByRegion;
    private int choice;
    private Change changed;

    CoordinatePicker(Activity owner,int format,String description,String[] formats) {
        this(owner,format,description,formats,false,false);
    }

    CoordinatePicker(Activity owner,int format,String description,String[] formats,boolean searchModes,boolean chooseByRegion) {
        super(owner);
        this.owner=owner;
        this.formats=formats;
        this.searchModes=searchModes;
        this.chooseByRegion=chooseByRegion;
        choice=format;
        setContentDescription(description);
        rebuild();
        setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            @Override public void onNothingSelected(AdapterView<?> parent) {}
            @Override public void onItemSelected(AdapterView<?> parent,View view,int position,long id) {
                if(position==getAdapter().getCount()-1) {
                    setSelection(index());
                    if(chooseByRegion)WorkspaceUi.showDialog(owner,new CoordinateRegions(owner)
                        .dialog(description,false,CoordinatePicker.this::update));
                    else open(owner,CoordinatePicker.this::update);
                }else if(position<standardCount()&&choice!=position-offset()) {
                    choice=position-offset();
                    if(getAdapter().getCount()>standardCount()+1)rebuild();
                    if(changed!=null)changed.choose(choice);
                }
            }
        });
    }

    int choice() {return choice;}
    void onChange(Change listener) {changed=listener;}

    private void update(int format) {
        choice=format;
        rebuild();
        if(changed!=null)changed.choose(choice);
    }

    private void rebuild() {
        ArrayList<String> items=new ArrayList<>();
        if(searchModes){
            items.add("Спроектировать местоположение");
            items.add("Поиск по имени");
        }
        items.addAll(Arrays.asList(formats));
        if(choice>=formats.length)items.add(CoordinateSettings.name(owner,choice));
        items.add(MORE);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(owner,android.R.layout.simple_spinner_item,items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        setAdapter(adapter);
        setSelection(index());
    }

    private int offset(){return searchModes?2:0;}
    private int standardCount(){return formats.length+offset();}
    private int index(){return choice<formats.length?choice+offset():standardCount();}

    static void open(Activity owner,Change selected) {
        CoordinateCatalog catalog=CoordinateSettings.catalog(owner);
        LinearLayout form=new LinearLayout(owner);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad=WorkspaceUi.dp(owner,16);
        form.setPadding(pad,0,pad,0);
        EditText search=new EditText(owner);
        search.setSingleLine(true);
        search.setHint("Код EPSG или название");
        search.setTypeface(WorkspaceUi.font(owner));
        form.addView(search,new LinearLayout.LayoutParams(-1,-2));
        ListView list=new ListView(owner);
        int height=WorkspaceUi.dp(owner,Math.min(460,Math.max(150,owner.getResources().getConfiguration().screenHeightDp-180)));
        form.addView(list,new LinearLayout.LayoutParams(-1,height));
        ArrayAdapter<CoordinateCatalog.Entry> rows=new ArrayAdapter<CoordinateCatalog.Entry>(owner,android.R.layout.simple_list_item_1,new ArrayList<>()){
            @Override public View getView(int position,View convert,android.view.ViewGroup parent) {
                TextView view=(TextView)super.getView(position,convert,parent);
                CoordinateCatalog.Entry entry=getItem(position);
                String accuracy=entry.accuracy>0?" · точность EPSG "+entry.accuracy+" м":"";
                view.setText(entry.title()+"\n"+entry.axes()+accuracy);
                view.setTypeface(WorkspaceUi.font(owner));
                return view;
            }
        };
        rows.addAll(catalog.search(""));
        list.setAdapter(rows);
        TextView empty=new TextView(owner);
        empty.setText(catalog==CoordinateCatalog.EMPTY?"Каталог EPSG недоступен":"Подходящих систем нет");
        form.addView(empty,new LinearLayout.LayoutParams(-1,-2));
        list.setEmptyView(empty);
        search.addTextChangedListener(new TextWatcher(){
            @Override public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            @Override public void onTextChanged(CharSequence s,int start,int before,int count) {
                rows.setNotifyOnChange(false);
                rows.clear();
                rows.addAll(catalog.search(s.toString()));
                rows.notifyDataSetChanged();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        AlertDialog dialog=new AlertDialog.Builder(owner).setTitle("Системы координат EPSG")
            .setView(form).setNegativeButton("Отмена",null).create();
        list.setOnItemClickListener((parent,view,position,id)->{
            int code=rows.getItem(position).code;
            dialog.dismiss();
            selected.choose(code);
        });
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            |WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show();
    }
}
