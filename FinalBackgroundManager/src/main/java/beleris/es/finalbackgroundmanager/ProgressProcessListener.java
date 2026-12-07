/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package beleris.es.finalbackgroundmanager;
/**
 *
 * @author edavid
 */
public interface ProgressProcessListener {
    public void onStartupTask(String TaskTitle, int maximun);
    public void onProgress(int ActualValue, String msgDetail);
    public void onEndTask(String msgFinal);
    public void onErrorTask(Throwable error);
}