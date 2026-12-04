/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.gamblingsearchfrontend.views

import org.jsoup.Jsoup
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.Application
import play.api.i18n.{Messages, MessagesApi}
import play.api.inject.guice.GuiceApplicationBuilder
import play.api.mvc.Request
import play.api.test.FakeRequest
import play.twirl.api.Html
import uk.gov.hmrc.gamblingsearchfrontend.views.html.{ErrorTemplate, Layout}

class LayoutSpec extends AnyWordSpec with Matchers with GuiceOneAppPerSuite:

  override def fakeApplication(): Application = GuiceApplicationBuilder().build()

  private given request: Request[?] = FakeRequest()
  private given messages: Messages  = app.injector.instanceOf[MessagesApi].preferred(request)

  "Layout" should:
    val layout  = app.injector.instanceOf[Layout]
    val content = Html("""<p id="content">content</p>""")

    "render the title and content" in:
      val doc = Jsoup.parse(layout(Some("Title"))(content).body)
      doc.title shouldBe "Title"
      doc.select("#content").size shouldBe 1

    "render content without a title" in:
      Jsoup.parse(layout()(content).body).select("#content").size shouldBe 1

    "render via render, f and ref" in:
      layout.render(Some("Title"), content, request, messages).body should include("content")
      layout.f(Some("Title"))(content)(request, messages).body should include("content")
      layout.ref shouldBe layout

  "ErrorTemplate" should:
    val template = app.injector.instanceOf[ErrorTemplate]

    "render the title, heading and message" in:
      val doc = Jsoup.parse(template("Title", "Heading", "Message").body)
      doc.title shouldBe "Title"
      doc.select("h1").text shouldBe "Heading"
      doc.select("p.govuk-body").text shouldBe "Message"

    "render via render, f and ref" in:
      template.render("Title", "Heading", "Message", request, messages).body should include("Heading")
      template.f("Title", "Heading", "Message")(request, messages).body should include("Heading")
      template.ref shouldBe template
