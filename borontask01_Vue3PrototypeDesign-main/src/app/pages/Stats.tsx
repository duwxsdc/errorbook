import React from 'react';
import { useNavigate } from 'react-router';
import { ChevronLeft, TrendingUp, Target, Award, Info } from 'lucide-react';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer, LineChart, Line } from 'recharts';

export const Stats = () => {
  const navigate = useNavigate();

  const barData = [
    { name: '数学', count: 42 },
    { name: '语文', count: 18 },
    { name: '英语', count: 25 },
    { name: '科学', count: 12 },
  ];

  const lineData = [
    { day: '06-20', count: 8 },
    { day: '06-21', count: 5 },
    { day: '06-22', count: 12 },
    { day: '06-23', count: 7 },
    { day: '06-24', count: 9 },
    { day: '06-25', count: 5 },
    { day: '06-26', count: 4 },
  ];

  const topWeakPoints = [
    { name: '长方形周长公式应用', count: 8, subject: '数学' },
    { name: '一般现在时动词单三', count: 6, subject: '英语' },
    { name: '古诗词生僻字默写', count: 5, subject: '语文' },
    { name: '光合作用实验步骤', count: 3, subject: '科学' },
  ];

  return (
    <div className="min-h-screen bg-gray-50 pb-24">
      <header className="px-5 py-6 flex items-center gap-4 bg-white sticky top-0 z-10 border-b border-gray-100">
        <button onClick={() => navigate(-1)}><ChevronLeft size={24} /></button>
        <h1 className="text-lg font-bold">学情数据报告</h1>
      </header>

      <div className="p-5 space-y-6">
        {/* Overview Cards */}
        <div className="grid grid-cols-2 gap-3">
          <div className="bg-gradient-to-br from-blue-600 to-blue-500 p-5 rounded-[24px] text-white shadow-lg shadow-blue-100 relative overflow-hidden">
            <Award className="absolute -right-2 -bottom-2 opacity-20 w-20 h-20" />
            <p className="text-[10px] opacity-80 mb-1">累计掌握</p>
            <p className="text-2xl font-bold">128 <span className="text-xs font-normal">道</span></p>
            <div className="mt-3 bg-white/20 h-1 rounded-full overflow-hidden">
              <div className="bg-white h-full w-[78%]"></div>
            </div>
          </div>
          <div className="bg-white p-5 rounded-[24px] shadow-sm border border-gray-50 flex flex-col justify-between">
            <div>
              <p className="text-[10px] text-gray-400 mb-1">总错题数</p>
              <p className="text-2xl font-bold text-gray-800">216 <span className="text-xs font-normal">道</span></p>
            </div>
            <p className="text-[10px] text-green-500 flex items-center gap-1">
              <TrendingUp size={10} /> 掌握率提高 12%
            </p>
          </div>
        </div>

        {/* Bar Chart: Subject Distribution */}
        <section className="bg-white p-5 rounded-[24px] shadow-sm space-y-4">
          <div className="flex justify-between items-center">
            <h3 className="font-bold text-sm text-gray-800">各学科错题分布</h3>
            <button className="text-gray-300"><Info size={16} /></button>
          </div>
          <div className="h-48 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={barData}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f5f5f5" />
                <XAxis dataKey="name" axisLine={false} tickLine={false} tick={{ fontSize: 10, fill: '#9ca3af' }} />
                <YAxis hide />
                <Tooltip cursor={{ fill: 'transparent' }} contentStyle={{ borderRadius: '12px', border: 'none', boxShadow: '0 4px 12px rgba(0,0,0,0.05)' }} />
                <Bar dataKey="count" fill="#2563eb" radius={[6, 6, 6, 6]} barSize={24} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </section>

        {/* Weak Points Ranking */}
        <section className="bg-white p-5 rounded-[24px] shadow-sm space-y-4">
          <h3 className="font-bold text-sm text-gray-800">薄弱知识点 TOP 4</h3>
          <div className="space-y-4">
            {topWeakPoints.map((point, i) => (
              <div key={point.name} className="flex items-center gap-4">
                <span className={`w-6 h-6 rounded-full flex items-center justify-center text-[10px] font-bold ${
                  i === 0 ? 'bg-orange-100 text-orange-600' : 'bg-gray-100 text-gray-400'
                }`}>
                  {i + 1}
                </span>
                <div className="flex-1">
                  <div className="flex justify-between items-center mb-1">
                    <span className="text-xs font-medium text-gray-800">{point.name}</span>
                    <span className="text-[10px] text-gray-400">{point.count}次错误</span>
                  </div>
                  <div className="bg-gray-50 h-1.5 rounded-full overflow-hidden">
                    <div 
                      className={`h-full rounded-full ${i === 0 ? 'bg-orange-500' : 'bg-blue-400'}`} 
                      style={{ width: `${(point.count / 10) * 100}%` }}
                    ></div>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </section>

        {/* New Question Trend */}
        <section className="bg-white p-5 rounded-[24px] shadow-sm space-y-4">
          <h3 className="font-bold text-sm text-gray-800">近期错题新增趋势</h3>
          <div className="h-40 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={lineData}>
                <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f5f5f5" />
                <XAxis dataKey="day" axisLine={false} tickLine={false} tick={{ fontSize: 10, fill: '#9ca3af' }} />
                <YAxis hide />
                <Tooltip />
                <Line type="monotone" dataKey="count" stroke="#2563eb" strokeWidth={3} dot={{ fill: '#2563eb', strokeWidth: 2, r: 4, stroke: '#fff' }} activeDot={{ r: 6 }} />
              </LineChart>
            </ResponsiveContainer>
          </div>
          <p className="text-[10px] text-center text-gray-400 italic">✨ 数据显示，孩子最近一周错题量正在稳步下降哦！</p>
        </section>
      </div>
    </div>
  );
};
